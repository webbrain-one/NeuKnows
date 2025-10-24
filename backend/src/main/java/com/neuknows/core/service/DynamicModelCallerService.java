package com.neuknows.core.service;

import com.neuknows.common.entity.User;
import com.neuknows.common.entity.UserApiKey;
import com.neuknows.common.exception.InvalidRequestException;
import com.neuknows.common.repository.UserApiKeyRepository;
import com.neuknows.core.model.factory.DynamicChatModelFactory;
import com.neuknows.core.model.interfaces.GenericChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 动态模型调用服务。 核心职责：根据用户偏好，决定是使用系统默认的ChatClient， 还是动态创建一个使用用户自定义API Key的客户端来完成调用。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DynamicModelCallerService {

    private final ChatClient defaultChatClient; // 系统默认的、基于Spring AI配置的客户端
    private final UserApiKeyRepository userApiKeyRepository;
    private final EncryptionService encryptionService;

    // 工厂是无状态的，可以直接new，无需作为Spring Bean
    private final DynamicChatModelFactory modelFactory = new DynamicChatModelFactory();

    /**
     * 执行AI调用。此方法会智能判断使用哪个模型。
     *
     * @param prompt Spring AI的Prompt对象，包含了系统指令、上下文和用户问题。
     * @param user 当前操作的用户。
     * @return AI模型的回复。
     */
    public String call(Prompt prompt, User user) {
        // 如果 user 为 null，直接走默认客户端
        if (user == null) {
            log.info("未提供用户信息，使用系统默认模型。");
            return defaultChatClient.prompt(prompt).call().content();
        }

        String provider = user.getUserProfile() != null ? user.getUserProfile().getPreferredProvider() : null;
        String modelName = user.getUserProfile() != null ? user.getUserProfile().getPreferredModelName() : null;

        // 分支一：用户未设置偏好，或设置不完整
        if (provider == null || provider.isBlank() || modelName == null || modelName.isBlank()) {
            log.info("用户 {} 未设置或未完整设置模型偏好，使用系统默认模型。", user.getUsername());
            return defaultChatClient.prompt(prompt).call().content();
        }

        // 分支二：用户已设置偏好，走动态调用逻辑
        log.info("用户 {} 已设置偏好，尝试使用 Provider: {}, Model: {}", user.getUsername(), provider, modelName);

        // 1. 查找并验证用户API Key
        Optional<UserApiKey> apiKeyOpt = userApiKeyRepository.findByUser_IdAndProviderName(user.getId(), provider);
        if (apiKeyOpt.isEmpty() || !apiKeyOpt.get().isEnabled()) {
            throw new InvalidRequestException("您选择的提供商 (" + provider + ") 未配置有效的API Key，请在个人中心设置。");
        }

        // 2. 解密API Key
        String decryptedApiKey = encryptionService.decrypt(apiKeyOpt.get().getApiKeyEncrypted());

        // 3. 通过工厂创建模型适配器
        GenericChatModel customModel = modelFactory.createModel(provider, decryptedApiKey);

        // 4. 调用适配器的generate方法
        // 注意：prompt.getContents() 会获取渲染后的完整字符串
        return customModel.generate(prompt.getContents(), modelName);
    }
}
