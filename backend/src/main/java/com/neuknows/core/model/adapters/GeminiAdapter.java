package com.neuknows.core.model.adapters;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import com.neuknows.core.model.interfaces.GenericChatModel;
import lombok.extern.slf4j.Slf4j;

/**
 * 适配器，用于调用Google Gemini系列模型。
 */
@Slf4j
public class GeminiAdapter implements GenericChatModel {

    private final Client client;

    /**
     * 构造函数。
     *
     * @param apiKey 用户的Google AI Studio API Key。
     */
    public GeminiAdapter(String apiKey) {
        this.client = Client.builder()
                .apiKey(apiKey)
                .build();
    }

    @Override
    public String generate(String prompt, String modelName) {
        try {
            log.info("向Gemini API发送请求，模型: {}", modelName);
            GenerateContentResponse response = client.models.generateContent(modelName, prompt, null);
            return response.text();
        } catch (Exception e) {
            log.error("调用Gemini API时出错: {}", e.getMessage(), e);
            throw new RuntimeException("调用Gemini API失败: " + e.getMessage(), e);
        }
    }
}
