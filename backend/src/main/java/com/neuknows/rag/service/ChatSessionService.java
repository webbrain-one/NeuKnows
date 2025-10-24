package com.neuknows.rag.service;

import java.util.List;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.neuknows.common.entity.enums.SessionType;
import com.neuknows.common.entity.ChatSession;
import com.neuknows.common.exception.ResourceNotFoundException;
import com.neuknows.common.repository.ChatSessionRepository;
import com.neuknows.rag.dto.ChatMessage;
import com.neuknows.rag.dto.ChatSessionDetailDTO;
import com.neuknows.rag.dto.ChatSessionSummaryDTO;
import com.neuknows.core.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatSessionService {

    private final ChatSessionRepository chatSessionRepository;
    private final RedisChatMemoryService redisChatMemoryService;
    private final FileStorageService fileStorageService;

    // 定义一个正则表达式来匹配Markdown格式的图片URL
    // ![任意字符](URL) -> 捕获组1就是URL
    private static final Pattern MARKDOWN_IMAGE_URL_PATTERN = Pattern.compile("!\\[.*?\\]\\((.*?)\\)");

    @Transactional(readOnly = true)
    public List<ChatSessionSummaryDTO> getUserSessions(Long userId) {
        return chatSessionRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                .stream()
                .map(this::mapToSummaryDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ChatSessionDetailDTO getSessionDetails(String sessionId, Long userId) {
        // 权限校验：确保会话属于当前用户
        ChatSession session = chatSessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("会话未找到或您无权访问"));

        // 从Redis获取完整的聊天记录
        List<ChatMessage> messages = redisChatMemoryService.getLastKMessages(sessionId, 1000); // 取足够多的历史

        return ChatSessionDetailDTO.builder()
                .id(session.getId())
                .title(session.getTitle())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .messages(messages)
                .build();
    }

    @Transactional
    public void deleteSession(String sessionId, Long userId) {
        // 权限校验
        ChatSession session = chatSessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("会话未找到或您无权删除"));

        // 如果会话是拍照问答类型，则清理关联的图片文件
        if (session.getSessionType() == SessionType.PHOTO_QA) {
            // 从Redis获取该会话的【所有】历史记录
            List<ChatMessage> allMessages = redisChatMemoryService.getLastKMessages(sessionId, Integer.MAX_VALUE);

            // 遍历所有消息，从中提取并删除图片
            allMessages.stream()
                    .map(ChatMessage::getContent) // 获取消息内容字符串
                    .forEach(content -> {
                        Matcher matcher = MARKDOWN_IMAGE_URL_PATTERN.matcher(content);
                        // 循环匹配一条消息中可能包含的所有图片URL
                        while (matcher.find()) {
                            String imageUrl = matcher.group(1); // 提取URL
                            log.info("从会话 {} 中找到待删除的图片URL: {}", sessionId, imageUrl);
                            fileStorageService.deleteFileByUrl(imageUrl);
                        }
                    });
        }

        // 从Redis删除聊天记录
        redisChatMemoryService.clearHistory(sessionId);
        log.info("已清除会话 {} 的Redis历史记录。", sessionId);

        // 从MySQL删除会话元数据
        chatSessionRepository.delete(session);
        log.info("已删除会话 {} 的数据库元数据。", sessionId);
    }

    // 重命名一个会话的标题。
    @Transactional
    public void renameSession(String sessionId, String newTitle, Long userId) {
        // 核心权限校验：确保会话属于当前用户
        ChatSession session = chatSessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("会话未找到或您无权操作"));

        // 更新标题
        session.setTitle(newTitle);

        // 保存更新。由于实体上有 @UpdateTimestamp，updatedAt 字段会自动更新。
        chatSessionRepository.save(session);

        log.info("用户 {} 已成功重命名会话 {} 的标题为: {}", userId, sessionId, newTitle);
    }

    private ChatSessionSummaryDTO mapToSummaryDTO(ChatSession session) {
        return ChatSessionSummaryDTO.builder()
                .id(session.getId())
                .title(session.getTitle())
                .updatedAt(session.getUpdatedAt())
                .build();
    }
}
