package com.neuknows.core.model.adapters;

import com.neuknows.core.model.interfaces.GenericChatModel;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import lombok.extern.slf4j.Slf4j;

/**
 * 适配器，用于调用所有兼容OpenAI API规范的模型。 (例如 OpenAI, DeepSeek, Moonshot 等)
 */
@Slf4j
public class OpenAiAdapter implements GenericChatModel {

    private final OpenAIClient client;

    /**
     * 构造函数。
     *
     * @param apiKey 用户的API Key。
     * @param baseUrl 对应服务的API基础URL。
     */
    public OpenAiAdapter(String apiKey, String baseUrl) {
        this.client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public String generate(String prompt, String modelName) {
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                .addUserMessage(prompt)
                .model(modelName)
                .build();

        try {
            log.info("向兼容OpenAI的API发送请求，模型: {}", modelName);
            ChatCompletion chatCompletion = client.chat().completions().create(params);
            return chatCompletion.choices().get(0).message().content()
                    .orElseThrow(() -> new RuntimeException("API返回了空的响应内容。"));
        } catch (Exception e) {
            log.error("调用兼容OpenAI的API时出错: {}", e.getMessage(), e);
            throw new RuntimeException("调用兼容OpenAI的API失败: " + e.getMessage(), e);
        }
    }
}
