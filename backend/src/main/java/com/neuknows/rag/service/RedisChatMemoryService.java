package com.neuknows.rag.service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neuknows.rag.dto.ChatMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisChatMemoryService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX = "chat_history:";

    /**
     * 向指定会话的聊天历史中添加一条新消息。
     *
     * @param sessionId 会话ID
     * @param message   要添加的聊天消息
     */
    public void addMessage(String sessionId, ChatMessage message) {
        String key = KEY_PREFIX + sessionId;
        try {
            String jsonMessage = objectMapper.writeValueAsString(message);
            // 从列表右侧推入新消息，保持时间顺序
            redisTemplate.opsForList().rightPush(key, jsonMessage);
        } catch (JsonProcessingException e) {
            log.error("序列化ChatMessage到JSON失败, sessionId: {}", sessionId, e);
            throw new RuntimeException("聊天消息序列化失败，无法存入历史记录", e);
            // 在生产环境中，这里可能需要一个更健壮的错误处理策略
        }
    }

    /**
     * 获取指定会话的最近K条消息。
     *
     * @param sessionId 会话ID
     * @param k         要获取的消息数量
     * @return 聊天消息列表
     */
    public List<ChatMessage> getLastKMessages(String sessionId, int k) {
        String key = KEY_PREFIX + sessionId;
        // range(key, -k, -1) 从列表末尾开始获取k个元素，-1代表最后一个元素
        List<String> rawMessages = redisTemplate.opsForList().range(key, -k, -1);

        if (rawMessages == null || rawMessages.isEmpty()) {
            return Collections.emptyList();
        }

        return rawMessages.stream()
                .map(this::deserializeMessage)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 清除指定会话的所有历史记录。
     *
     * @param sessionId 会话ID
     */
    public void clearHistory(String sessionId) {
        redisTemplate.delete(KEY_PREFIX + sessionId);
        log.info("已清除会话历史, sessionId: {}", sessionId);
    }
    
    private ChatMessage deserializeMessage(String json) {
        try {
            return objectMapper.readValue(json, ChatMessage.class);
        } catch (JsonProcessingException e) {
            log.error("反序列化JSON到ChatMessage失败: {}", json, e);
            return null; // 或者可以返回一个表示错误的消息对象
        }
    }

    /**
     * 获取指定会话的最近K条消息，并转换为Spring AI的Message对象列表。
     *
     * @param sessionId 会话ID
     * @param k         要获取的消息数量
     * @return Spring AI 的 Message 列表
     */
    public List<Message> getLastKMessagesAsSpringAiMessages(String sessionId, int k) {
        List<ChatMessage> chatMessages = getLastKMessages(sessionId, k);
        return chatMessages.stream()
                .map(cm -> {
                    if ("user".equalsIgnoreCase(cm.getType())) {
                        return new UserMessage(cm.getContent());
                    } else if ("ai".equalsIgnoreCase(cm.getType())) {
                        // Spring AI 期望模型的回复是 AssistantMessage 类型
                        return new org.springframework.ai.chat.messages.AssistantMessage(cm.getContent());
                    }
                    return null;
                })
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }
}