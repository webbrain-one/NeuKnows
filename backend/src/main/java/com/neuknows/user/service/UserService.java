package com.neuknows.user.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.neuknows.common.entity.Role;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.UserApiKey;
import com.neuknows.common.entity.UserProfile;
import com.neuknows.common.entity.VerificationData;
import com.neuknows.common.entity.enums.CertificationStatus;
import com.neuknows.common.entity.enums.VerificationType;
import com.neuknows.common.exception.ConflictException;
import com.neuknows.common.exception.InvalidRequestException;
import com.neuknows.common.exception.ResourceNotFoundException;
import com.neuknows.common.repository.RoleRepository;
import com.neuknows.common.repository.UserApiKeyRepository;
import com.neuknows.common.repository.UserProfileRepository;
import com.neuknows.common.repository.UserRepository;
import com.neuknows.common.repository.VerificationDataRepository;
import com.neuknows.core.service.EncryptionService;
import com.neuknows.core.service.FileStorageService;
import com.neuknows.core.service.JwtService;
import com.neuknows.user.dto.ApiKeyConfigRequest;
import com.neuknows.user.dto.ApiKeyConfigResponse;
import com.neuknows.user.dto.CertificationRequest;
import com.neuknows.user.dto.ChangePasswordRequestDTO;
import com.neuknows.user.dto.ModelPreferenceRequest;
import com.neuknows.user.dto.ProfileUpdateResponseDTO;
import com.neuknows.user.dto.UpdateProfileRequestDTO;
import com.neuknows.user.dto.UserProfileDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserApiKeyRepository userApiKeyRepository;
    private final EncryptionService encryptionService;
    private final RoleRepository roleRepository;
    private final VerificationDataRepository verificationDataRepository;
    private final JwtService jwtService;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    // 注入默认头像URL
    @Value("${app.url.default-avatar}")
    private String defaultAvatarUrl;

    @Transactional(readOnly = true)
    public UserProfileDTO getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户未找到，ID: " + userId));

        // 用户资料是懒加载的，可能不存在，所以用 findById
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElse(new UserProfile()); // 如果没有，创建一个空对象以防空指针

        // 判断头像URL是否存在，不存在则使用默认值
        String avatarUrl = (userProfile.getAvatarUrl() != null && !userProfile.getAvatarUrl().isBlank())
                ? userProfile.getAvatarUrl()
                : defaultAvatarUrl;

        return UserProfileDTO.builder()
                .username(user.getUsername())
                .email(user.getEmail())
                .role(userProfile.getCurrentRole() != null ? userProfile.getCurrentRole().getRoleDesc() : user.getDefaultRole().getRoleDesc())
                .certificationStatus(userProfile.getCertificationStatus())
                .realName(userProfile.getRealName())
                .studentId(userProfile.getStudentId())
                .teacherId(userProfile.getTeacherId())
                .gender(userProfile.getGender() != null ? userProfile.getGender().name() : null)
                .department(userProfile.getDepartment())
                .studentType(userProfile.getStudentType() != null ? userProfile.getStudentType().name() : null)
                .avatarUrl(avatarUrl)
                .preferredProvider(userProfile.getPreferredProvider())
                .preferredModelName(userProfile.getPreferredModelName())
                .build();
    }

    @Transactional(readOnly = true)
    public List<ApiKeyConfigResponse> getApiKeyConfigs(Long userId) {
        return userApiKeyRepository.findByUser_Id(userId).stream()
                .map(this::mapToApiKeyConfigResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ApiKeyConfigResponse saveApiKeyConfig(Long userId, ApiKeyConfigRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户未找到，ID: " + userId));

        // 查找是否已存在该提供商的配置
        UserApiKey userApiKey = userApiKeyRepository.findByUser_IdAndProviderName(userId, request.getProviderName())
                .orElse(new UserApiKey()); // 如果不存在，则创建一个新实例

        userApiKey.setUser(user);
        userApiKey.setProviderName(request.getProviderName());
        // 【安全核心】加密 API Key
        userApiKey.setApiKeyEncrypted(encryptionService.encrypt(request.getApiKey()));
        userApiKey.setEnabled(request.isEnabled());

        UserApiKey saved = userApiKeyRepository.save(userApiKey);
        return mapToApiKeyConfigResponse(saved);
    }

    private ApiKeyConfigResponse mapToApiKeyConfigResponse(UserApiKey entity) {
        return ApiKeyConfigResponse.builder()
                .providerName(entity.getProviderName())
                .isEnabled(entity.isEnabled())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    /**
     * 执行用户身份认证的核心方法
     *
     * @param userId 发起认证的用户ID
     * @param request 包含认证信息的请求体
     * @return 更新后的用户个人资料 DTO
     */
    @Transactional
    public UserProfileDTO performIdentityCertification(Long userId, CertificationRequest request) {
        // 1. 获取 User 实体，这是我们所有操作的入口点
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户未找到，ID: " + userId));

        // 2. 从 User 中获取或创建一个新的 UserProfile
        UserProfile userProfile = user.getUserProfile();
        if (userProfile == null) {
            userProfile = UserProfile.builder().user(user).userId(userId).build();
            // 将新创建的 profile 设置回 user 对象，建立双向关联
            user.setUserProfile(userProfile);
        }

        // 3. 业务检查
        if (userProfile.getCertificationStatus() == CertificationStatus.VERIFIED) {
            throw new InvalidRequestException("您已完成认证，请勿重复操作。");
        }

        // 4. 查找认证数据 
        VerificationData verificationData = verificationDataRepository
                .findByVerificationTypeAndIdentifierValueAndFullName(
                        request.getIdentityType(),
                        request.getIdentityNumber(),
                        request.getRealName())
                .orElseThrow(() -> new ResourceNotFoundException("认证失败：您提供的学号/工号与姓名不匹配。"));
        if (verificationData.isUsed()) {
            throw new ConflictException("认证失败：该学号/工号已被其他账号绑定。");
        }

        // 5. 获取目标角色 
        String targetRoleName = request.getIdentityType() == VerificationType.STUDENT ? "ROLE_STUDENT" : "ROLE_TEACHER";
        Role targetRole = roleRepository.findByRoleName(targetRoleName)
                .orElseThrow(() -> new ResourceNotFoundException("系统错误：目标角色 '" + targetRoleName + "' 未找到。"));

        // 6. 更新所有实体状态
        verificationData.setUsed(true);
        verificationData.setUsedByUser(user);

        userProfile.setRealName(request.getRealName());
        userProfile.setCertificationStatus(CertificationStatus.VERIFIED);
        userProfile.setCurrentRole(targetRole);
        if (request.getIdentityType() == VerificationType.STUDENT) {
            userProfile.setStudentId(request.getIdentityNumber());
        } else {
            userProfile.setTeacherId(request.getIdentityNumber());
        }
        userProfile.setGender(verificationData.getGender());
        userProfile.setDepartment(verificationData.getDepartment());
        userProfile.setStudentType(verificationData.getStudentType());

        user.setDefaultRole(targetRole);
        userRepository.save(user);

        // 8. 返回DTO
        return getUserProfile(userId); // 复用 getUserProfile 方法以确保数据一致性
    }

    /**
     * 更新用户的个人资料，如用户名和头像。
     *
     * @param userId 当前用户的ID
     * @param request 包含待更新字段的请求DTO
     * @return 更新后的完整用户资料DTO
     */
    @Transactional
    public ProfileUpdateResponseDTO updateProfile(Long userId, UpdateProfileRequestDTO request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户未找到，ID: " + userId));

        UserProfile userProfile = user.getUserProfile();
        if (userProfile == null) {
            userProfile = UserProfile.builder().user(user).userId(userId).build();
            user.setUserProfile(userProfile);
        }

        String newAccessToken = null;

        // 更新用户名 (如果提供了新的用户名)
        if (request.getUsername() != null && !request.getUsername().isBlank() && !request.getUsername().equals(user.getUsername())) {
            // 检查新用户名是否已被占用
            if (userRepository.existsByUsername(request.getUsername())) {
                throw new ConflictException("用户名 " + request.getUsername() + " 已被占用");
            }
            user.setUsername(request.getUsername());
            // 用户名已更改，需要重新签发JWT
            // 注意：此时 user 对象中的用户名已经是新的了
            newAccessToken = jwtService.generateToken(user);
        }

        // 更新头像URL (如果提供了新的URL)
        if (request.getAvatarUrl() != null) {
            String oldAvatarUrl = userProfile.getAvatarUrl();
            userProfile.setAvatarUrl(request.getAvatarUrl());

            // 如果旧的URL存在，并且不是默认头像，则删除旧文件
            if (oldAvatarUrl != null && !oldAvatarUrl.isBlank() && !oldAvatarUrl.equals(defaultAvatarUrl)) {
                fileStorageService.deleteAvatar(oldAvatarUrl);
            }
        }

        userRepository.save(user);

        return ProfileUpdateResponseDTO.builder()
                .userProfile(getUserProfile(userId)) // 复用现有的方法获取最新的profile DTO
                .accessToken(newAccessToken) // 如果没改用户名，这里就是null
                .build();
    }

    /**
     * 更新用户的模型偏好设置
     *
     * @param userId 当前用户ID
     * @param request 包含新偏好设置的请求体
     * @return 更新后的UserProfileDTO
     */
    @Transactional
    public UserProfileDTO updateModelPreference(Long userId, ModelPreferenceRequest request) {
        // 1. 获取用户和其个人资料
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户未找到，ID: " + userId));

        UserProfile userProfile = user.getUserProfile();
        if (userProfile == null) {
            // 如果用户还没有profile，为他创建一个
            userProfile = UserProfile.builder().user(user).userId(userId).build();
            user.setUserProfile(userProfile);
        }

        // 2. 更新偏好字段
        // 如果前端传来的是空字符串，我们视为null，以便可以清空设置
        String provider = (request.getProviderName() != null && !request.getProviderName().isBlank()) ? request.getProviderName() : null;
        String model = (request.getModelName() != null && !request.getModelName().isBlank()) ? request.getModelName() : null;

        userProfile.setPreferredProvider(provider);
        userProfile.setPreferredModelName(model);

        // 3. 保存更新
        // 由于user和userProfile的级联关系，保存user即可
        userRepository.save(user);

        // 4. 返回更新后的完整个人资料
        return getUserProfile(userId); // 复用现有的DTO转换逻辑
    }

    /**
     * 修改用户密码。
     *
     * @param userId 当前用户的ID
     * @param request 包含当前密码、新密码和确认密码的请求体
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequestDTO request) {
        // 1. 验证新密码和确认密码是否一致
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new InvalidRequestException("新密码和确认密码不匹配。");
        }

        // 2. 查找用户实体
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户未找到，ID: " + userId));

        // 3. 验证当前密码是否正确
        //    使用 passwordEncoder.matches() 方法来比较明文密码和数据库中的哈希值
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new InvalidRequestException("当前密码不正确。");
        }

        // 4. 不能将新密码设置成与旧密码一样
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new InvalidRequestException("新密码不能与当前密码相同。");
        }

        // 5. 将新密码加密并更新到用户实体
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));

        // 6. 保存用户
        userRepository.save(user);

        log.info("用户 {} 已成功修改密码。", user.getUsername());
    }
}
