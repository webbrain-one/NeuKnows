package com.neuknows.rag.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.neuknows.common.entity.ChatSession;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.SessionType;
import com.neuknows.common.repository.ChatSessionRepository;
import com.neuknows.rag.dto.ChatMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class SessionManagementService {

    private final ChatSessionRepository chatSessionRepository;
    private final RedisChatMemoryService redisChatMemoryService;

    /**
     * 为一次新的交互创建或获取会话ID，并在必要时创建会话元数据。 这是一个独立的事务单元。
     *
     * @param existingSessionId 可选的，已存在的会话ID
     * @param user 当前用户
     * @param sessionType 会话类型
     * @param titleContent 用于生成标题的内容（例如，问题、课程名）
     * @return 最终确定的会话ID（新的或已有的）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String manageSession(String existingSessionId, User user, SessionType sessionType, String titleContent) {
        if (existingSessionId != null && !existingSessionId.isBlank()) {
            // 如果提供了 sessionId，验证它是否存在且属于该用户
            chatSessionRepository.findByIdAndUserId(existingSessionId, user.getId())
                    .orElseThrow(() -> new IllegalArgumentException("指定的会话不存在或您无权访问。"));
            return existingSessionId;
        }

        // 创建新会话
        String newSessionId = UUID.randomUUID().toString();
        String title = generateTitle(titleContent, sessionType);

        ChatSession newSession = ChatSession.builder()
                .id(newSessionId)
                .user(user)
                .title(title)
                .sessionType(sessionType)
                .build();
        chatSessionRepository.save(newSession);
        log.info("已为用户 {} 创建新的会话 (类型: {}), SessionId: {}", user.getUsername(), sessionType, newSessionId);
        return newSessionId;
    }

    /**
     * 将一次完整的问答交互记录到Redis中。
     *
     * @param sessionId 会话ID
     * @param userInput 用户的输入内容（序列化为字符串）
     * @param aiResponse AI的输出内容（序列化为字符串）
     */
    public void recordInteraction(String sessionId, String userInput, String aiResponse) {
        redisChatMemoryService.addMessage(sessionId, new ChatMessage("user", userInput));
        redisChatMemoryService.addMessage(sessionId, new ChatMessage("ai", aiResponse));
        log.info("已为会话 {} 记录新的交互历史。", sessionId);
    }

    private String generateTitle(String content, SessionType type) {
        String baseTitle = content.length() > 50 ? content.substring(0, 50) + "..." : content;
        return switch (type) {
            case RESUME_ANALYSIS ->
                "简历分析 - " + baseTitle;
            case QUESTION_GEN ->
                "试题生成 - " + baseTitle;
            case SYLLABUS_GEN ->
                "大纲生成 - " + baseTitle;
            default ->
                baseTitle;
        };
    }
}
