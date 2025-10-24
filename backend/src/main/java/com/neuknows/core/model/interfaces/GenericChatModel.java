package com.neuknows.core.model.interfaces;

/**
 * 通用聊天模型接口。 定义了一个标准方法，用于与不同厂商的AI模型进行交互，以屏蔽底层SDK的差异。
 */
public interface GenericChatModel {

    /**
     * 向AI模型发送请求并获取生成的文本内容。
     *
     * @param prompt 完整的用户输入或经过处理的提示文本。
     * @param modelName 要调用的具体模型名称 (例如 "gpt-4o", "gemini-1.5-pro")。
     * @return 模型生成的回复字符串。
     * @throws RuntimeException 如果在调用API过程中发生错误。
     */
    String generate(String prompt, String modelName);
}
