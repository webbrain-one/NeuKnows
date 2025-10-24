package com.neuknows.student.service;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MimeType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.common.entity.ChatSession;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.ApiFunctionType;
import com.neuknows.common.entity.enums.SessionType;
import com.neuknows.common.exception.AiServiceException;
import com.neuknows.common.exception.FileUploadException;
import com.neuknows.common.exception.InvalidRequestException;
import com.neuknows.common.exception.ResourceNotFoundException;
import com.neuknows.common.repository.ChatSessionRepository;
import com.neuknows.core.service.ApiTrackingService;
import com.neuknows.core.service.FileStorageService;
import com.neuknows.rag.dto.ChatMessage;
import com.neuknows.rag.service.RedisChatMemoryService;
import com.neuknows.student.dto.PhotoQaResponseDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentQnaService {

    private final ChatModel chatModel;
    private final ChatSessionRepository chatSessionRepository;
    private final RedisChatMemoryService redisChatMemoryService;
    private final FileStorageService fileStorageService;
    private final ApiTrackingService apiTrackingService;

    private static final List<String> ALLOWED_IMAGE_TYPES = List.of(
            MediaType.IMAGE_JPEG_VALUE,
            MediaType.IMAGE_PNG_VALUE,
            MediaType.IMAGE_GIF_VALUE);

    private static final String SYSTEM_PROMPT = """
            你是一个耐心且专业的学习辅导老师。你的任务是分析用户上传的题目图片和附加问题。
            你的回答应该结构清晰，并总是遵循以下格式：

            ### 题目识别
            [这里是你从图片中识别出的完整题目文字和内容]

            ### 解题思路
            [这里是解决这个问题的核心思路和方法论]

            ### 详细步骤
            1.  **第一步**: [详细解释第一步的操作和原理]
            2.  **第二步**: [详细解释第二步的操作和原理]
            3.  ...

            ### 核心知识点
            -   **知识点一**: [解释这道题所考察的第一个核心概念]
            -   **知识点二**: [解释第二个核心概念]

            请确保你的回答准确、易于理解，并直接提供解答，不要包含任何额外的对话或开场白。在后续的追问中，请根据历史对话上下文进行回答。
            """;

    @Transactional
    public PhotoQaResponseDTO processQuestion(MultipartFile image, String optionalQuestion, String sessionId,
            User currentUser) {
        // 1. 输入校验与会话管理
        final boolean isNewSession = (sessionId == null || sessionId.isBlank());
        if (isNewSession && (image == null || image.isEmpty())) {
            throw new InvalidRequestException("开启新的问答必须上传一张图片。");
        }

        String imageUrl = null;
        // 如果上传了图片，则先保存它
        if (image != null && !image.isEmpty()) {
            validateImage(image);
            imageUrl = fileStorageService.storeQnaImage(image, currentUser.getId());
        }

        final String finalSessionId = isNewSession ? UUID.randomUUID().toString() : sessionId;

        if (isNewSession) {
            createNewPhotoQaSession(finalSessionId, "拍照问答", currentUser);
        } else {
            chatSessionRepository.findByIdAndUserId(sessionId, currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("指定的会话不存在或您无权访问。"));
        }

        String questionText = (optionalQuestion == null || optionalQuestion.isBlank()) ? "请帮我解答这道题。" : optionalQuestion;

        try {
            // 2. 加载历史消息
            List<Message> history = redisChatMemoryService.getLastKMessagesAsSpringAiMessages(finalSessionId, 50);

            // 3. 使用流式API构建和调用模型
            log.info("向多模态模型发送请求, SessionId: {}", finalSessionId);

            String aiAnswer = ChatClient.create(chatModel)
                    .prompt()
                    .system(SYSTEM_PROMPT)
                    .messages(history) // 将历史记录注入
                    .user(userSpec -> { // 使用构建器来创建UserMessage
                        userSpec.text(questionText);
                        if (image != null && !image.isEmpty()) {
                            try {
                                byte[] imageData = image.getBytes();
                                Media media = new Media(MimeType.valueOf(image.getContentType()),
                                        new ByteArrayResource(imageData));
                                userSpec.media(media);
                            } catch (IOException e) {
                                // 在lambda中无法直接抛出受检异常，包装成运行时异常
                                throw new UncheckedIOExceptionWrapper(e);
                            }
                        }
                    })
                    .call()
                    .content();

            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.PHOTO_QA, finalSessionId, true,
                    "SYSTEM_DEFAULT");

            // 4. 更新历史记录
            String userHistoryInput = questionText;
            if (imageUrl != null) {
                // 使用Markdown格式来组合文本和图片URL，便于前端解析渲染
                userHistoryInput = String.format("%s\n![上传的图片](%s)", questionText, imageUrl);
            }
            redisChatMemoryService.addMessage(finalSessionId, new ChatMessage("user", userHistoryInput));
            redisChatMemoryService.addMessage(finalSessionId, new ChatMessage("ai", aiAnswer));

            // 5. 构建响应
            return PhotoQaResponseDTO.builder()
                    .answer(aiAnswer)
                    .sessionId(finalSessionId)
                    .build();

        } catch (UncheckedIOExceptionWrapper e) { // 捕获我们自己包装的异常
            log.error("读取上传图片字节流时发生IO异常", e.getCause());
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.PHOTO_QA, finalSessionId, false,
                    "SYSTEM_DEFAULT");
            throw new FileUploadException("读取上传文件内容时发生内部错误。");
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("AI服务请求失败，状态码: {}, 响应体: {}", e.getStatusCode(), e.getResponseBodyAsString(), e);
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.PHOTO_QA, finalSessionId, false,
                    "SYSTEM_DEFAULT");
            throw new AiServiceException("AI服务调用失败，请稍后重试。", HttpStatus.valueOf(e.getStatusCode().value()), e);
        } catch (RestClientException e) {
            log.error("无法连接到AI服务", e);
            apiTrackingService.trackApiCall(currentUser.getId(), ApiFunctionType.PHOTO_QA, finalSessionId, false,
                    "SYSTEM_DEFAULT");
            throw new AiServiceException("无法连接到AI服务，请检查网络或服务状态。", HttpStatus.SERVICE_UNAVAILABLE, e);
        }
    }

    private void validateImage(MultipartFile image) {
        if (!ALLOWED_IMAGE_TYPES.contains(image.getContentType())) {
            throw new FileUploadException("文件格式不支持，请上传JPG或PNG格式的图片。");
        }
    }

    private void createNewPhotoQaSession(String sessionId, String title, User user) {
        ChatSession newSession = ChatSession.builder()
                .id(sessionId)
                .user(user)
                .title(title)
                .sessionType(SessionType.PHOTO_QA)
                .build();
        chatSessionRepository.save(newSession);
        log.info("已为用户 {} 创建新的拍照问答会话, SessionId: {}", user.getUsername(), sessionId);
    }

    // 创建一个私有静态内部类来包装IOException
    private static class UncheckedIOExceptionWrapper extends RuntimeException {

        public UncheckedIOExceptionWrapper(IOException cause) {
            super(cause);
        }
    }
}
