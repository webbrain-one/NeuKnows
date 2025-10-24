package com.neuknows.teacher.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neuknows.common.entity.PersonalDocument;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.ApiFunctionType;
import com.neuknows.common.entity.enums.SessionType;
import com.neuknows.common.exception.AiServiceException;
import com.neuknows.common.exception.InvalidRequestException;
import com.neuknows.common.repository.PersonalDocumentRepository;
import com.neuknows.core.service.ApiTrackingService;
import com.neuknows.core.service.DynamicModelCallerService;
import com.neuknows.rag.service.SessionManagementService;
import com.neuknows.teacher.dto.QuestionGenerationRequestDTO;
import com.neuknows.teacher.dto.QuestionGenerationResponseDTO;
import com.neuknows.teacher.dto.SyllabusGenerationRequestDTO;
import com.neuknows.teacher.dto.SyllabusGenerationResponseDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeacherAssistanceService {

    private final DynamicModelCallerService dynamicModelCallerService;
    private final ObjectMapper objectMapper;
    private final VectorStore vectorStore;
    private final PersonalDocumentRepository personalDocumentRepository;
    private final SessionManagementService sessionManagementService;
    private final ApiTrackingService apiTrackingService;

    @Value("classpath:/prompts/question-generation-prompt.st")
    private Resource questionPromptResource;

    @Value("classpath:/prompts/syllabus-generation-prompt.st")
    private Resource syllabusPromptResource;

    public QuestionGenerationResponseDTO generateQuestions(QuestionGenerationRequestDTO request, User currentUser) {
        String sessionId = sessionManagementService.manageSession(
                request.getSessionId(), // 从请求DTO中获取
                currentUser,
                SessionType.QUESTION_GEN,
                request.getCourseName());

        String context = "无特定参考材料，请基于通用知识出题。";

        // RAG模式：如果教师提供了个人文档ID
        if (!CollectionUtils.isEmpty(request.getPersonalDocumentIds())) {
            context = getContextFromPersonalDocuments(request.getPersonalDocumentIds(), request.getKnowledgePoints(),
                    currentUser);
        }

        PromptTemplate promptTemplate = new PromptTemplate(questionPromptResource);
        Prompt prompt = promptTemplate.create(Map.of(
                "courseName", request.getCourseName(),
                "knowledgePoints", String.join(", ", request.getKnowledgePoints()),
                "questionTypes", String.join(", ", request.getQuestionTypes()),
                "countPerType", request.getCountPerType(),
                "context", context));

        QuestionGenerationResponseDTO response = callAiAndParse(prompt, QuestionGenerationResponseDTO.class,
                currentUser, ApiFunctionType.QUESTION_GEN, sessionId);
        response.setSessionId(sessionId); // 设置sessionId

        // 记录交互
        try {
            String userInputJson = objectMapper.writeValueAsString(request);
            String aiResponseJson = objectMapper.writeValueAsString(response);
            sessionManagementService.recordInteraction(sessionId, userInputJson, aiResponseJson);
        } catch (JsonProcessingException e) {
            log.error("序列化教师服务交互记录失败", e);
        }

        return response;
    }

    public SyllabusGenerationResponseDTO generateSyllabus(SyllabusGenerationRequestDTO request, User currentUser) {
        String sessionId = sessionManagementService.manageSession(
                request.getSessionId(), // 从请求DTO中获取
                currentUser,
                SessionType.SYLLABUS_GEN,
                request.getCourseName());

        PromptTemplate promptTemplate = new PromptTemplate(syllabusPromptResource);
        Prompt prompt = promptTemplate.create(Map.of(
                "courseName", request.getCourseName(),
                "courseHours", request.getCourseHours(),
                "targetAudience", request.getTargetAudience(),
                "keyTopics", String.join(", ", request.getKeyTopics())));

        SyllabusGenerationResponseDTO response = callAiAndParse(prompt, SyllabusGenerationResponseDTO.class,
                currentUser, ApiFunctionType.SYLLABUS_GEN, sessionId);
        response.setSessionId(sessionId); // 设置sessionId

        // 记录交互
        try {
            String userInputJson = objectMapper.writeValueAsString(request);
            String aiResponseJson = objectMapper.writeValueAsString(response);
            sessionManagementService.recordInteraction(sessionId, userInputJson, aiResponseJson);
        } catch (JsonProcessingException e) {
            log.error("序列化教师服务交互记录失败", e);
        }

        return response;
    }

    private String getContextFromPersonalDocuments(List<Long> docIds, List<String> knowledgePoints, User currentUser) {
        // 安全校验：确保所有文档都属于当前教师
        List<PersonalDocument> docs = personalDocumentRepository.findAllById(docIds);
        if (docs.size() != docIds.size()
                || docs.stream().anyMatch(doc -> !doc.getUser().getId().equals(currentUser.getId()))) {
            throw new InvalidRequestException("包含无效或不属于您的文档ID。");
        }

        // 使用知识点作为查询问题，在指定文档范围内进行RAG检索
        String query = "请根据以下知识点总结相关内容: " + String.join(", ", knowledgePoints);

        String docIdFilter = docIds.stream().map(String::valueOf).collect(Collectors.joining("', '"));
        String filterExpression = String.format(
                "document_type == 'personal' && user_id == '%s' && document_id IN ['%s']",
                currentUser.getId(), docIdFilter);

        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .filterExpression(filterExpression)
                .topK(250) // 检索更多相关块以提供充足上下文
                .build();

        log.info("为教师 {} 执行RAG出题检索，过滤器: {}", currentUser.getUsername(), filterExpression);
        List<Document> relevantDocs = vectorStore.similaritySearch(searchRequest);

        if (relevantDocs == null || relevantDocs.isEmpty()) {
            return "在您提供的文档中未找到与知识点直接相关的内容。";
        }

        return relevantDocs.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));
    }

    private <T> T callAiAndParse(Prompt prompt, Class<T> responseType, User currentUser, ApiFunctionType functionType,
            String sessionId) {
        String provider = currentUser.getUserProfile() != null
                && currentUser.getUserProfile().getPreferredProvider() != null
                        ? currentUser.getUserProfile().getPreferredProvider()
                        : "SYSTEM_DEFAULT";
        try {
            log.info("开始为教师 {} 调用AI模型...", currentUser.getUsername());
            String jsonResponse = dynamicModelCallerService.call(prompt, currentUser);
            log.info("成功获取AI模型响应。");
            log.debug("AI返回的原始JSON: {}", jsonResponse);

            String cleanJson = extractJsonFromString(jsonResponse);
            if (cleanJson.isEmpty()) {
                log.error("无法从AI的原始响应中提取出有效的JSON内容。原始响应: {}", jsonResponse);
                throw new AiServiceException("AI服务响应格式异常，无法提取分析结果。", HttpStatus.BAD_GATEWAY);
            }
            log.debug("提取出的纯净JSON: {}", cleanJson);

            apiTrackingService.trackApiCall(currentUser.getId(), functionType, sessionId, true, provider);

            return objectMapper.readValue(cleanJson, responseType);
        } catch (JsonProcessingException e) {
            log.error("AI返回的响应无法解析为JSON ({}): {}", responseType.getSimpleName(), e.getMessage());
            apiTrackingService.trackApiCall(currentUser.getId(), functionType, sessionId, false, provider);
            throw new AiServiceException("AI服务响应格式错误，请稍后重试。", HttpStatus.BAD_GATEWAY, e);
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("AI服务请求失败，状态码: {}, 响应体: {}", e.getStatusCode(), e.getResponseBodyAsString(), e);
            apiTrackingService.trackApiCall(currentUser.getId(), functionType, sessionId, false, provider);
            throw new AiServiceException("AI服务调用失败，请稍后重试。", HttpStatus.valueOf(e.getStatusCode().value()), e);
        } catch (RestClientException e) {
            log.error("无法连接到AI服务", e);
            apiTrackingService.trackApiCall(currentUser.getId(), functionType, sessionId, false, provider);
            throw new AiServiceException("无法连接到AI服务，请检查网络或服务状态。", HttpStatus.SERVICE_UNAVAILABLE, e);
        }
    }

    private String extractJsonFromString(String rawString) {
        if (rawString == null || rawString.isBlank()) {
            return "";
        }
        int firstBrace = rawString.indexOf('{');
        int lastBrace = rawString.lastIndexOf('}');

        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            return rawString.substring(firstBrace, lastBrace + 1).trim();
        }
        return "";
    }
}
