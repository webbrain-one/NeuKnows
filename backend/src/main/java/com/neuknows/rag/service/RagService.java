package com.neuknows.rag.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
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
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import com.neuknows.common.entity.enums.SessionType;
import java.util.Optional;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neuknows.common.entity.ChatSession;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.ApiFunctionType;
import com.neuknows.common.exception.AiServiceException;
import com.neuknows.common.repository.ChatSessionRepository;
import com.neuknows.core.service.ApiTrackingService;
import com.neuknows.core.service.DynamicModelCallerService;
import com.neuknows.rag.dto.ChatMessage;
import com.neuknows.rag.dto.RagQueryRequest;
import com.neuknows.rag.dto.RagQueryResponse;
import com.neuknows.rag.dto.SourceDTO;
import com.neuknows.rag.exception.NoRelevantDocsFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class RagService {

    private final VectorStore vectorStore;
    private final RedisChatMemoryService chatMemoryService;
    private final ChatSessionRepository chatSessionRepository;
    private final DynamicModelCallerService dynamicModelCallerService;
    private final ApiTrackingService apiTrackingService;

    @Value("classpath:/prompts/rag-prompt.st")
    private Resource ragPromptResource;

    @Value("classpath:/prompts/hyde-context-prompt.st")
    private Resource hydeContextPromptResource;

    /**
     * 【功能一：公共知识库查询】 - 对所有用户开放 (包括游客) 此方法只在公共文档中进行向量检索。
     *
     * @param request 包含问题的请求
     * @return RAG查询结果
     */
    public RagQueryResponse queryPublic(RagQueryRequest request) {
        Objects.requireNonNull(request, "查询请求不能为空");
        Objects.requireNonNull(request.getQuestion(), "问题不能为空");
        log.info("执行公共知识库查询: '{}'", request.getQuestion());

        // 1. 处理 Session ID
        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString();
            log.info("公共查询未提供sessionId，创建新会话: {}", sessionId);
        }

        // 调用HyDE重写查询。对于公共查询，user参数传null，会使用系统默认模型。
        String effectiveQuery = rewriteQueryWithHyDE(request.getQuestion(), sessionId, null);

        // 2. 构建只查询 'public' 类型文档的向量搜索请求
        SearchRequest searchRequest = SearchRequest.builder()
                .query(effectiveQuery)
                .filterExpression("document_type == 'public'") // 关键：只搜索公共文档
                .topK(500) // 检索最相关的10个文档块
                .build();

        try {
            // 3. 执行向量检索
            List<Document> candidateDocs = vectorStore.similaritySearch(searchRequest);
            List<Document> relevantDocs = rerankDocuments(request.getQuestion(), candidateDocs, null);

            // 4. 调用正确的方法，并传入 sessionId
            RagQueryResponse response = buildResponse(
                    request.getQuestion(),
                    relevantDocs,
                    sessionId,
                    null);

            apiTrackingService.trackApiCall(null, ApiFunctionType.PUBLIC_QUERY, sessionId, true, "SYSTEM_DEFAULT");

            // 5. 在响应中设置 sessionId
            response.setSessionId(sessionId);
            return response;

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("AI service request failed with status {}: {}", e.getStatusCode(), e.getMessage());
            HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
            apiTrackingService.trackApiCall(null, ApiFunctionType.PUBLIC_QUERY, request.getSessionId(), false,
                    "SYSTEM_DEFAULT");
            throw new AiServiceException("AI服务调用失败，请稍后重试。", status, e);
        } catch (RestClientException e) {
            log.error("AI service connection failed: {}", e.getMessage());
            apiTrackingService.trackApiCall(null, ApiFunctionType.PUBLIC_QUERY, request.getSessionId(), false,
                    "SYSTEM_DEFAULT");
            throw new AiServiceException("无法连接到AI服务，请检查网络或服务状态。", HttpStatus.SERVICE_UNAVAILABLE, e);
        }
    }

    /**
     * 【功能二：组合知识库查询】 - 对已登录用户开放 此方法会同时在“公共文档”和“当前用户的个人文档”中进行检索。
     * 此方法现在是所有登录用户RAG查询的统一入口，它会根据会话类型进行智能分发。
     *
     * @param request     包含问题的请求
     * @param currentUser 当前登录的用户实体
     * @return RAG查询结果
     */
    public RagQueryResponse queryCombined(RagQueryRequest request, User currentUser) {
        Objects.requireNonNull(request, "查询请求不能为空");
        Objects.requireNonNull(request.getQuestion(), "问题不能为空");
        Objects.requireNonNull(currentUser, "当前用户不能为空");

        // 检查会话类型，决定查询策略
        if (request.getSessionId() != null && !request.getSessionId().isBlank()) {
            Optional<ChatSession> sessionOpt = chatSessionRepository.findById(request.getSessionId());
            if (sessionOpt.isPresent()) {
                ChatSession session = sessionOpt.get();

                // 【分支一】教务问答
                if (session.getSessionType() == SessionType.ACADEMIC_QUERY) {
                    log.info("检测到教务问答会话 (SessionId: {})，将执行专属查询逻辑。", request.getSessionId());
                    request.setFilterExpression(String.format(
                            "document_type == 'personal' && user_id == '%s' && category == 'ACADEMIC_RECORDS'",
                            currentUser.getId()));
                    return queryWithFilter(request, currentUser);
                }

                // 【分支二】拍照搜题追问
                if (session.getSessionType() == SessionType.PHOTO_QA) {
                    log.info("检测到拍照搜题追问 (SessionId: {})，将执行纯对话逻辑。", request.getSessionId());
                    // 直接调用纯对话生成方法并返回
                    return generatePureChatResponse(request, currentUser);
                }
            }
        }

        log.info("用户 '{}' 执行组合知识库查询: '{}'", currentUser.getUsername(), request.getQuestion());

        // 1. 处理 Session ID
        String sessionId = request.getSessionId();
        boolean isNewSession = false;
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString();
            isNewSession = true;
            log.info("未提供sessionId，创建新会话: {}", sessionId);
        }

        // 如果是新会话，则创建元数据记录
        if (isNewSession) {
            createNewSessionMetadata(sessionId, request.getQuestion(), currentUser, SessionType.RAG_CHAT);
        }

        try {
            // 调用HyDE重写查询，这次传入currentUser，以便使用用户的自定义模型（如果配置了）
            String effectiveQuery = rewriteQueryWithHyDE(request.getQuestion(), sessionId, currentUser);

            // 2. 独立检索个人知识库
            String personalFilter = String.format(
                    "document_type == 'personal' && user_id == '%s' && category == 'GENERAL'",
                    currentUser.getId());
            SearchRequest personalSearchRequest = SearchRequest.builder()
                    .query(effectiveQuery)
                    .filterExpression(personalFilter)
                    .topK(250) // 从个人文档中取最相关的5个块
                    .build();

            log.info("正在检索个人知识库...");
            List<Document> personalDocs = vectorStore.similaritySearch(personalSearchRequest);
            log.info("找到 {} 个相关的个人文档块。", personalDocs.size());

            // 3. 独立检索公共知识库
            String publicFilter = "document_type == 'public'";
            SearchRequest publicSearchRequest = SearchRequest.builder()
                    .query(request.getQuestion())
                    .filterExpression(publicFilter)
                    .topK(250) // 从公共文档中取最相关的5个块
                    .build();

            log.info("正在检索公共知识库...");
            List<Document> publicDocs = vectorStore.similaritySearch(publicSearchRequest);
            log.info("找到 {} 个相关的公共文档块。", publicDocs.size());

            // 4. 合并两次检索的结果
            List<Document> candidateDocs = new ArrayList<>();
            candidateDocs.addAll(personalDocs);
            candidateDocs.addAll(publicDocs);
            List<Document> relevantDocs = rerankDocuments(request.getQuestion(), candidateDocs, currentUser);

            // 5. 调用包含多轮对话逻辑的构建响应方法
            RagQueryResponse response = buildResponse(
                    request.getQuestion(),
                    relevantDocs,
                    sessionId,
                    currentUser);

            String provider = currentUser.getUserProfile() != null ? currentUser.getUserProfile().getPreferredProvider()
                    : "SYSTEM_DEFAULT";
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.RAG_CHAT, sessionId, true, provider);

            // 6. 在最终响应中设置sessionId，以便前端可以获取
            response.setSessionId(sessionId);
            return response;

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("AI service request failed with status {}: {}", e.getStatusCode(), e.getMessage());
            HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
            String provider = currentUser.getUserProfile() != null ? currentUser.getUserProfile().getPreferredProvider()
                    : "SYSTEM_DEFAULT";
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.RAG_CHAT, request.getSessionId(),
                    false, provider);
            throw new AiServiceException("AI服务调用失败，请稍后重试。", status, e);
        } catch (RestClientException e) {
            log.error("AI service connection failed: {}", e.getMessage());
            String provider = currentUser.getUserProfile() != null ? currentUser.getUserProfile().getPreferredProvider()
                    : "SYSTEM_DEFAULT";
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.RAG_CHAT, request.getSessionId(),
                    false, provider);
            throw new AiServiceException("无法连接到AI服务，请检查网络或服务状态。", HttpStatus.SERVICE_UNAVAILABLE, e);
        }
    }

    /**
     * 【功能三：带过滤器的组合查询】 - 供内部服务调用（如 StudentService）
     * 此方法允许传入一个自定义的元数据过滤表达式来精确控制搜索范围。
     *
     * @param request     包含问题和过滤表达式的请求
     * @param currentUser 当前登录的用户实体
     * @return RAG查询结果
     */
    public RagQueryResponse queryWithFilter(RagQueryRequest request, User currentUser) {
        Objects.requireNonNull(request.getFilterExpression(), "过滤器表达式不能为空");
        log.info("用户 '{}' 执行带过滤器的查询: '{}', 过滤器: '{}'",
                currentUser.getUsername(), request.getQuestion(), request.getFilterExpression());

        String sessionId = request.getSessionId();

        SearchRequest searchRequest = SearchRequest.builder()
                .query(request.getQuestion())
                .filterExpression(request.getFilterExpression())
                .topK(500)
                .build();

        try {
            List<Document> relevantDocs = vectorStore.similaritySearch(searchRequest);
            RagQueryResponse response = buildResponse(request.getQuestion(), relevantDocs, sessionId, currentUser);
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.ACADEMIC_QUERY, sessionId, true,
                    "SYSTEM_DEFAULT");
            response.setSessionId(sessionId);
            return response;
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("AI service request failed with status {}: {}", e.getStatusCode(), e.getMessage());
            HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
            String provider = currentUser.getUserProfile() != null ? currentUser.getUserProfile().getPreferredProvider()
                    : "SYSTEM_DEFAULT";
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.ACADEMIC_QUERY, sessionId, true,
                    provider);
            throw new AiServiceException("AI服务调用失败，请稍后重试。", status, e);
        } catch (RestClientException e) {
            log.error("AI service connection failed: {}", e.getMessage());
            String provider = currentUser.getUserProfile() != null ? currentUser.getUserProfile().getPreferredProvider()
                    : "SYSTEM_DEFAULT";
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.ACADEMIC_QUERY, sessionId, true,
                    provider);
            throw new AiServiceException("无法连接到AI服务，请检查网络或服务状态。", HttpStatus.SERVICE_UNAVAILABLE, e);
        }
    }

    // 在数据库中创建一个新的会话元数据记录。
    private void createNewSessionMetadata(String sessionId, String firstQuestion, User user, SessionType sessionType) {
        // 截取第一句问题作为标题，限制长度
        String title = firstQuestion.length() > 250 ? firstQuestion.substring(0, 250) + "..." : firstQuestion;

        ChatSession newSession = ChatSession.builder()
                .id(sessionId)
                .user(user)
                .title(title)
                .sessionType(sessionType)
                .build();
        chatSessionRepository.save(newSession);
        log.info("已为用户 {} 创建新的会话元数据, sessionId: {}", user.getUsername(), sessionId);
    }

    /**
     * 【代码复用工具方法】 从检索到的文档列表生成最终的RAG响应。
     *
     * @param question     用户的原始问题
     * @param relevantDocs 从向量数据库检索出的相关文档列表
     * @param sessionId    当前会话ID
     * @return 封装好的 RagQueryResponse
     */
    private RagQueryResponse buildResponse(String question, List<Document> relevantDocs, String sessionId, User user) {
        if (relevantDocs.isEmpty()) {
            throw new NoRelevantDocsFoundException("抱歉，在知识库中找不到与您问题相关的信息。");
        }

        // 1. 从Redis获取对话历史
        List<ChatMessage> historyMessages = chatMemoryService.getLastKMessages(sessionId, 50); // 获取最近10条对话记录

        // 2. 手动构建历史字符串
        StringBuilder historyBuilder = new StringBuilder();
        if (historyMessages.isEmpty()) {
            historyBuilder.append("无历史对话。");
        } else {
            for (ChatMessage msg : historyMessages) {
                if ("user".equals(msg.getType())) {
                    historyBuilder.append("用户: ").append(msg.getContent()).append("\n");
                } else if ("ai".equals(msg.getType())) {
                    historyBuilder.append("助手: ").append(msg.getContent()).append("\n");
                }
            }
        }
        String history = historyBuilder.toString();

        // 3. 准备上下文和来源
        String context = relevantDocs.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));

        List<SourceDTO> sources = relevantDocs.stream()
                .map(doc -> {
                    Map<String, Object> metadata = doc.getMetadata();
                    long docId = Long.parseLong(metadata.getOrDefault("document_id", "0").toString());
                    String sourceName = metadata.getOrDefault("file_name", "未知来源").toString(); // 使用文件名作为来源名
                    String topic = metadata.getOrDefault("topic", "个人文档").toString(); // 个人文档可能没有topic

                    return SourceDTO.builder()
                            .documentId(docId)
                            .sourceName(sourceName)
                            .topic(topic)
                            .content(doc.getText())
                            .build();
                })
                .collect(Collectors.toList());

        // 4. 将历史记录注入Prompt
        PromptTemplate promptTemplate = new PromptTemplate(ragPromptResource);
        Prompt prompt = promptTemplate.create(Map.of(
                "history", history, // 传入手动构建好的 history 字符串
                "context", context,
                "question", question));

        log.debug("向LLM发送的完整Prompt: {}", prompt.getContents());

        String answer = dynamicModelCallerService.call(prompt, user);

        // 3. 将新的问答对存入Redis
        chatMemoryService.addMessage(sessionId, new ChatMessage("user", question));
        chatMemoryService.addMessage(sessionId, new ChatMessage("ai", answer));
        log.info("已更新会话历史, sessionId: {}", sessionId);

        return RagQueryResponse.builder()
                .answer(answer)
                .sources(sources)
                .build();
    }

    /**
     * 使用HyDE（Hypothetical Document Embeddings）结合对话上下文重写用户的原始查询。
     * 这个方法会请求大模型根据用户问题和历史对话生成一个“假设性的答案”，然后用这个答案的向量去搜索，
     * 因为假设性答案在格式和内容上更接近知识库文档，所以搜索效果通常会更好。
     *
     * @param originalQuestion 用户的原始问题
     * @param sessionId        当前会话ID，用于获取上下文
     * @param user             当前用户，用于确定调用哪个模型 (系统默认或用户自定义)
     * @return 经过LLM重写后的高质量查询字符串（即假设性文档）
     */
    private String rewriteQueryWithHyDE(String originalQuestion, String sessionId, User user) {
        log.info("正在为问题 '{}' (Session: {}) 执行带上下文的HyDE重写...", originalQuestion, sessionId);

        // 1. 获取对话历史
        String historyString;
        if (sessionId == null || sessionId.isBlank()) {
            historyString = "无"; // 如果没有sessionId，则没有历史记录
        } else {
            // 获取最近的5条对话（10条消息），防止上下文过长
            List<ChatMessage> historyMessages = chatMemoryService.getLastKMessages(sessionId, 10);
            if (historyMessages.isEmpty()) {
                historyString = "无";
            } else {
                historyString = historyMessages.stream()
                        .map(msg -> msg.getType() + ": " + msg.getContent())
                        .collect(Collectors.joining("\n"));
            }
        }

        log.debug("用于HyDE重写的上下文历史: \n{}", historyString);

        // 2. 使用新的、带上下文的Prompt模板
        PromptTemplate hydePromptTemplate = new PromptTemplate(hydeContextPromptResource);
        Prompt hydePrompt = hydePromptTemplate.create(Map.of(
                "history", historyString,
                "question", originalQuestion));

        try {
            // 3. 调用LLM进行重写
            String hypotheticalDocument = dynamicModelCallerService.call(hydePrompt, user);
            log.info("为问题 '{}' 生成的上下文感知假设性文档: {}", originalQuestion, hypotheticalDocument);

            // 返回这个假设性文档作为新的查询
            return hypotheticalDocument;
        } catch (Exception e) {
            // 如果HyDE调用失败（例如网络问题、API Key错误），我们不能中断整个流程
            // 而是应该优雅地降级，使用用户的原始问题继续搜索
            log.warn("HyDE重写失败，将使用原始问题进行搜索。错误: {}", e.getMessage());
            return originalQuestion;
        }
    }

    /**
     * 使用大模型对召回的文档进行重排序。
     * 
     * @param originalQuestion  用户的原始问题
     * @param documentsToRerank 候选文档列表
     * @param user              当前用户
     * @return 经过重排序和筛选后的文档列表
     */
    private List<Document> rerankDocuments(String originalQuestion, List<Document> documentsToRerank, User user) {
        if (documentsToRerank == null || documentsToRerank.isEmpty()) {
            return new ArrayList<>();
        }

        log.info("对 {} 个召回的文档进行重排序...", documentsToRerank.size());

        // 将所有文档内容格式化，并编号
        StringBuilder docsContentBuilder = new StringBuilder();
        for (int i = 0; i < documentsToRerank.size(); i++) {
            docsContentBuilder.append("--- Document[").append(i).append("] ---\n");
            docsContentBuilder.append(documentsToRerank.get(i).getText()).append("\n\n");
        }

        // 查看输入给Reranker的内容是否正确
        log.debug("Rerank - 用户原始问题: {}", originalQuestion);
        log.debug("Rerank - 候选文档内容: \n{}", docsContentBuilder.toString());

        // 一个强大的Rerank Prompt
        String rerankPromptText = """
                你是一个严谨的文档相关性分析助手。下面有一个用户问题和一份文档列表，列表中每个文档都有一个唯一的索引号 [Document-ID]。
                你的任务是：
                1. 仔细阅读用户问题。
                2. 评估列表中的每个文档与该问题的相关性。
                3. 返回一个JSON数组，其中包含所有你认为“相关”的文档的索引号。
                4. 请将返回的索引号按照相关性从高到低排序。

                返回格式必须是纯粹的JSON数组，不需要任何markdown形式。
                例如，如果 Document[0], Document[5] 和 Document[2] 是最相关的，且0号最相关，2号次之，则返回：[0, 5, 2]
                如果没有任何文档相关，请返回一个空的JSON数组：[]

                --- 用户问题 ---
                {question}

                --- 文档列表 ---
                {documents}
                """;

        PromptTemplate rerankPromptTemplate = new PromptTemplate(rerankPromptText);
        Prompt rerankPrompt = rerankPromptTemplate.create(Map.of(
                "question", originalQuestion,
                "documents", docsContentBuilder.toString()));

        List<Document> finalDocs;

        try {
            String originalResponse = dynamicModelCallerService.call(rerankPrompt, user);
            String jsonResponse = extractJsonFromString(originalResponse);
            log.debug("Reranker模型返回的原始JSON: {}", jsonResponse);

            // 解析LLM返回的JSON数组
            ObjectMapper objectMapper = new ObjectMapper();
            List<Integer> rankedIndices = objectMapper.readValue(jsonResponse, new TypeReference<List<Integer>>() {
            });

            // 检查Reranker返回的结果是否为空
            if (rankedIndices.isEmpty()) {
                log.warn("Rerank - Reranker模型认为没有任何文档相关，返回了空列表。将执行兜底策略。");
                // 触发兜底逻辑
                throw new IllegalStateException("Reranker returned an empty list.");
            }

            // 根据返回的索引和顺序，构建新的文档列表
            List<Document> rerankedDocs = new ArrayList<>();
            for (Integer index : rankedIndices) {
                if (index >= 0 && index < documentsToRerank.size()) {
                    rerankedDocs.add(documentsToRerank.get(index));
                }
            }

            finalDocs = rerankedDocs.stream().limit(5).collect(Collectors.toList());
            log.info("Rerank - 重排序完成，筛选出 {} 个最相关的文档。", finalDocs.size());
        } catch (Exception e) {
            // 【统一的兜底逻辑】无论是AI调用失败、JSON解析失败，还是返回空列表，都执行此逻辑
            log.warn("Rerank - 重排序流程发生异常或返回空结果 (异常类型: {})，执行兜底策略：返回原始召回结果的前5个。", e.getClass().getSimpleName());
            log.debug("Rerank - 异常详情: ", e);
            finalDocs = documentsToRerank.stream().limit(5).collect(Collectors.toList());
        }
        return finalDocs;
    }

    // 从一个可能包含Markdown代码块标记的字符串中提取纯净的JSON内容。
    private String extractJsonFromString(String rawString) {
        if (rawString == null || rawString.isBlank()) {
            return "";
        }
        // 寻找第一个 '[' 和最后一个 ']' 的位置
        int firstBrace = rawString.indexOf('[');
        int lastBrace = rawString.lastIndexOf(']');

        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            // 截取从第一个 '[' 到最后一个 ']' 的所有内容
            return rawString.substring(firstBrace, lastBrace + 1).trim();
        }
        return ""; // 如果找不到有效的JSON结构，返回空字符串
    }

    /**
     * 【新增私有方法】
     * 处理纯对话场景（如拍照搜题的后续追问），不涉及RAG。
     *
     * @param request     包含问题的请求
     * @param currentUser 当前用户
     * @return RagQueryResponse (只包含 answer 和 sessionId)
     */
    private RagQueryResponse generatePureChatResponse(RagQueryRequest request, User currentUser) {
        String sessionId = request.getSessionId();
        String question = request.getQuestion();
        String provider = currentUser.getUserProfile() != null ? currentUser.getUserProfile().getPreferredProvider()
                : "SYSTEM_DEFAULT";

        try {
            // 1. 获取历史对话
            List<ChatMessage> historyMessages = chatMemoryService.getLastKMessages(sessionId, 20);

            // 2. 构建历史字符串
            StringBuilder historyBuilder = new StringBuilder();
            if (!historyMessages.isEmpty()) {
                for (ChatMessage msg : historyMessages) {
                    historyBuilder.append(msg.getType().equals("user") ? "用户: " : "助手: ")
                            .append(msg.getContent()).append("\n");
                }
            } else {
                historyBuilder.append("无历史对话。");
            }

            // 3. 构建 Prompt (注意：我们这里用一个通用的对话Prompt，而不是RAG的)
            String promptText = """
                    你是一个乐于助人的AI助手。请根据下面的对话历史，回答用户的新问题。

                    --- 对话历史 ---
                    {history}

                    --- 用户新问题 ---
                    {question}
                    """;
            PromptTemplate promptTemplate = new PromptTemplate(promptText);
            Prompt prompt = promptTemplate.create(Map.of("history", historyBuilder.toString(), "question", question));

            // 4. 调用模型
            String answer = dynamicModelCallerService.call(prompt, currentUser);

            // 5. 更新历史记录
            chatMemoryService.addMessage(sessionId, new ChatMessage("user", question));
            chatMemoryService.addMessage(sessionId, new ChatMessage("ai", answer));

            // 6. 记录API调用
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.PHOTO_QA, sessionId, true, provider);

            // 7. 构建响应
            return RagQueryResponse.builder()
                    .answer(answer)
                    .sessionId(sessionId)
                    .sources(null) // 纯对话，没有sources
                    .build();

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("AI service request failed with status {}: {}", e.getStatusCode(), e.getMessage());
            HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.PHOTO_QA, sessionId, false, provider);
            throw new AiServiceException("AI服务调用失败，请稍后重试。", status, e);
        } catch (RestClientException e) {
            log.error("AI service connection failed: {}", e.getMessage());
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.PHOTO_QA, sessionId, false, provider);
            throw new AiServiceException("无法连接到AI服务，请检查网络或服务状态。", HttpStatus.SERVICE_UNAVAILABLE, e);
        }
    }
}
