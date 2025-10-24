package com.neuknows.common.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class AiConfig {
    
    /**
     * 为 ChatModel 解决唯一性冲突。
     * @param geminiChatModel Spring 会注入名为 "vertexAiGeminiChat" 的 ChatModel Bean。
     * @return 返回我们希望作为默认的 ChatModel。
     */
    @Bean
    @Primary
    public ChatModel primaryChatModel(@Qualifier("vertexAiGeminiChat") ChatModel geminiChatModel) {
        return geminiChatModel;
    }

    /**
     * 为 EmbeddingModel 解决唯一性冲突。
     * @param vertexAiEmbeddingModel Spring 会注入名为 "textEmbedding" 的 EmbeddingModel Bean。
     * @return 返回我们希望作为默认的 EmbeddingModel。
     */
    @Bean
    @Primary
    public EmbeddingModel primaryEmbeddingModel(@Qualifier("textEmbedding") EmbeddingModel vertexAiEmbeddingModel) {
        return vertexAiEmbeddingModel;
    }

    /**
     * 创建最终的 ChatClient。
     * 它会自动使用我们标记为 @Primary 的 primaryChatModel。
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}