package com.neuknows.student.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neuknows.common.exception.AiServiceException;
import com.neuknows.common.exception.FileUploadException;
import com.neuknows.common.exception.InvalidRequestException;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.ApiFunctionType;
import com.neuknows.core.service.ApiTrackingService;
import com.neuknows.core.service.DynamicModelCallerService;
import com.neuknows.student.dto.ResumeAnalysisRequestDTO;
import com.neuknows.student.dto.ResumeAnalysisResponseDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import com.neuknows.common.entity.enums.SessionType;
import com.neuknows.rag.service.SessionManagementService;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentResumeService {

    private final DynamicModelCallerService dynamicModelCallerService;
    private final ObjectMapper objectMapper;
    private final SessionManagementService sessionManagementService;
    private final ApiTrackingService apiTrackingService;

    @Value("classpath:/prompts/resume-analysis-prompt.st")
    private Resource resumeAnalysisPromptResource;

    private static final List<String> ALLOWED_RESUME_TYPES = List.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" // .docx
    );

    public ResumeAnalysisResponseDTO analyze(ResumeAnalysisRequestDTO request, User currentUser) {
        // 1. 输入校验与文本提取
        String resumeContent;
        if (request.getResumeFile() != null && !request.getResumeFile().isEmpty()) {
            validateResumeFile(request.getResumeFile());
            resumeContent = extractTextFromFile(request.getResumeFile());
        } else if (request.getResumeText() != null && !request.getResumeText().isBlank()) {
            resumeContent = request.getResumeText();
        } else {
            throw new InvalidRequestException("请上传简历文件或粘贴简历文本。");
        }

        // 2. 会话管理
        String sessionId = sessionManagementService.manageSession(
                request.getSessionId(),
                currentUser,
                SessionType.RESUME_ANALYSIS,
                request.getJobDescription() // 使用JD作为生成标题的内容
        );

        // 3. 准备Prompt
        PromptTemplate promptTemplate = new PromptTemplate(resumeAnalysisPromptResource);
        Prompt prompt = promptTemplate.create(Map.of(
                "resumeContent", resumeContent,
                "jobDescription", request.getJobDescription()
        ));

        String provider = currentUser.getUserProfile() != null && currentUser.getUserProfile().getPreferredProvider() != null
                ? currentUser.getUserProfile().getPreferredProvider()
                : "SYSTEM_DEFAULT";

        try {
            // 4. 调用AI模型
            log.info("开始为用户 {} 调用AI进行简历分析...", currentUser.getUsername());
            String jsonResponse = dynamicModelCallerService.call(prompt, currentUser);
            log.info("成功获取AI分析结果。");
            log.debug("AI返回的原始JSON响应: {}", jsonResponse);

            // 4. 预处理AI响应，提取纯净的JSON字符串
            String cleanJson = extractJsonFromString(jsonResponse);
            if (cleanJson.isEmpty()) {
                log.error("无法从AI的原始响应中提取出有效的JSON内容。原始响应: {}", jsonResponse);
                throw new AiServiceException("AI服务响应格式异常，无法提取分析结果。", HttpStatus.BAD_GATEWAY);
            }
            log.debug("提取出的纯净JSON: {}", cleanJson);
            ResumeAnalysisResponseDTO analysisResult = objectMapper.readValue(cleanJson, ResumeAnalysisResponseDTO.class);
            analysisResult.setSessionId(sessionId); // 在响应中设置sessionId

            // 5. 记录交互历史
            String userInputJson = objectMapper.writeValueAsString(request); // 将整个请求对象作为用户输入
            String aiResponseJson = objectMapper.writeValueAsString(analysisResult); // 将结果作为AI输出
            sessionManagementService.recordInteraction(sessionId, userInputJson, aiResponseJson);

            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.RESUME_ANALYSIS, sessionId, true, provider);

            return analysisResult;

        } catch (JsonProcessingException e) {
            log.error("AI返回的响应无法解析为JSON: {}", e.getMessage());
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.RESUME_ANALYSIS, sessionId, false, provider);
            throw new AiServiceException("AI服务响应格式错误，请稍后重试。", HttpStatus.BAD_GATEWAY, e);
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("AI服务请求失败，状态码: {}, 响应体: {}", e.getStatusCode(), e.getResponseBodyAsString(), e);
            throw new AiServiceException("AI服务调用失败，请稍后重试。", HttpStatus.valueOf(e.getStatusCode().value()), e);
        } catch (RestClientException e) {
            log.error("无法连接到AI服务", e);
            throw new AiServiceException("无法连接到AI服务，请检查网络或服务状态。", HttpStatus.SERVICE_UNAVAILABLE, e);
        }
    }

    private void validateResumeFile(MultipartFile file) {
        if (!ALLOWED_RESUME_TYPES.contains(file.getContentType())) {
            throw new FileUploadException("文件格式不支持，请上传PDF或DOCX格式的简历。");
        }
    }

    private String extractTextFromFile(MultipartFile file) {
        AutoDetectParser parser = new AutoDetectParser();
        BodyContentHandler handler = new BodyContentHandler(-1);
        Metadata metadata = new Metadata();
        ParseContext context = new ParseContext();
        try (InputStream stream = file.getInputStream()) {
            parser.parse(stream, handler, metadata, context);
            String content = handler.toString();
            if (content.isBlank()) {
                throw new FileUploadException("无法从文件中提取任何文本内容，请检查文件是否为空或已损坏。");
            }
            return content;
        } catch (Exception e) {
            log.error("从简历文件 {} 提取文本时发生错误", file.getOriginalFilename(), e);
            throw new FileUploadException("解析简历文件失败，请检查文件格式是否正确。");
        }
    }

    // 从一个可能包含Markdown代码块标记的字符串中提取纯净的JSON内容。
    private String extractJsonFromString(String rawString) {
        if (rawString == null || rawString.isBlank()) {
            return "";
        }
        // 寻找第一个 '{' 和最后一个 '}' 的位置
        int firstBrace = rawString.indexOf('{');
        int lastBrace = rawString.lastIndexOf('}');

        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            // 截取从第一个 '{' 到最后一个 '}' 的所有内容
            return rawString.substring(firstBrace, lastBrace + 1).trim();
        }
        return ""; // 如果找不到有效的JSON结构，返回空字符串
    }
}
