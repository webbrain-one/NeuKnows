package com.neuknows.core.model.factory;

import com.neuknows.core.model.adapters.GeminiAdapter;
import com.neuknows.core.model.adapters.OpenAiAdapter;
import com.neuknows.core.model.interfaces.GenericChatModel;

/**
 * 动态聊天模型的实例工厂。 根据提供商名称，创建并返回具体的模型适配器实例。
 */
public class DynamicChatModelFactory {

    /**
     * 根据提供商名称和API Key创建对应的聊天模型实例。
     *
     * @param provider 厂商名称 (例如 "openai", "gemini")。不区分大小写。
     * @param apiKey 对应厂商的API Key。
     * @return 实现了 GenericChatModel 接口的模型实例。
     * @throws IllegalArgumentException 如果提供商不受支持。
     */
    public GenericChatModel createModel(String provider, String apiKey) {
        if (provider == null || provider.isBlank()) {
            throw new IllegalArgumentException("提供商名称不能为空。");
        }

        switch (provider.toLowerCase()) {
            case "openai":
                return new OpenAiAdapter(apiKey, "https://api.openai.com/v1/");
            case "gemini":
                return new GeminiAdapter(apiKey);
            case "deepseek":
                return new OpenAiAdapter(apiKey, "https://api.deepseek.com/v1");
            case "moonshot":
                return new OpenAiAdapter(apiKey, "https://api.moonshot.cn/v1");
            // 未来可在这里添加更多厂商
            default:
                throw new IllegalArgumentException("不支持的提供商: " + provider);
        }
    }
}
