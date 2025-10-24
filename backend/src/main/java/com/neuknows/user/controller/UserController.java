package com.neuknows.user.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.common.entity.User;
import com.neuknows.user.dto.ApiKeyConfigRequest;
import com.neuknows.user.dto.ApiKeyConfigResponse;
import com.neuknows.user.dto.CertificationRequest;
import com.neuknows.user.dto.ChangePasswordRequestDTO;
import com.neuknows.user.dto.ModelPreferenceRequest;
import com.neuknows.user.dto.ProfileUpdateResponseDTO;
import com.neuknows.user.dto.UpdateProfileRequestDTO;
import com.neuknows.user.dto.UserProfileDTO;
import com.neuknows.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
// 确保只有登录用户才能访问此控制器下的所有接口
@PreAuthorize("isAuthenticated()")
public class UserController {

    private final UserService userService;

    /**
     * 获取当前登录用户的个人资料
     *
     * @param currentUser Spring Security 自动注入的当前用户实体
     * @return 包含用户详细资料的 ApiResponse
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileDTO>> getMyProfile(@AuthenticationPrincipal User currentUser) {
        UserProfileDTO userProfile = userService.getUserProfile(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("个人资料获取成功", userProfile));
    }

    /**
     * 处理用户身份认证请求
     *
     * @param currentUser 当前登录用户
     * @param request 包含认证信息的请求体
     * @return 认证成功后更新的个人资料
     */
    @PostMapping("/certification")
    public ResponseEntity<ApiResponse<UserProfileDTO>> requestIdentityCertification(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody CertificationRequest request) {
        UserProfileDTO updatedProfile = userService.performIdentityCertification(currentUser.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("身份认证成功", updatedProfile));
    }

    /**
     * 获取当前用户的所有 API Key 配置
     *
     * @param currentUser 当前登录用户
     * @return API Key 配置列表
     */
    @GetMapping("/api-keys")
    public ResponseEntity<ApiResponse<List<ApiKeyConfigResponse>>> getMyApiKeys(@AuthenticationPrincipal User currentUser) {
        List<ApiKeyConfigResponse> apiKeys = userService.getApiKeyConfigs(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("API Key列表获取成功", apiKeys));
    }

    /**
     * 新增或更新一个 API Key 配置
     *
     * @param currentUser 当前登录用户
     * @param request 包含API Key信息的请求体
     * @return 更新后的单个API Key配置信息
     */
    @PostMapping("/api-keys")
    public ResponseEntity<ApiResponse<ApiKeyConfigResponse>> saveMyApiKey(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody ApiKeyConfigRequest request) {
        ApiKeyConfigResponse savedApiKey = userService.saveApiKeyConfig(currentUser.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("API Key配置保存成功", savedApiKey));
    }

    /**
     * 更新当前用户的个人资料（如用户名、头像）
     *
     * @param currentUser 当前登录用户
     * @param request 包含待更新字段的请求体
     * @return 更新后的用户个人资料
     */
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<ProfileUpdateResponseDTO>> updateUserProfile(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody UpdateProfileRequestDTO request) {
        ProfileUpdateResponseDTO responseData = userService.updateProfile(currentUser.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("个人资料更新成功", responseData));
    }

    /**
     * 更新当前用户的模型偏好设置
     *
     * @param currentUser 当前登录用户
     * @param request 包含偏好信息的请求体
     * @return 更新后的个人资料
     */
    @PostMapping("/profile/model-preference")
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateMyModelPreference(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody ModelPreferenceRequest request
    ) {
        UserProfileDTO updatedProfile = userService.updateModelPreference(currentUser.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("模型偏好更新成功", updatedProfile));
    }

    /**
     * 修改当前用户的密码。
     *
     * @param currentUser 当前登录的用户
     * @param request 包含密码信息的请求体
     * @return 成功响应
     */
    @PostMapping("/password/change")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody ChangePasswordRequestDTO request) {

        userService.changePassword(currentUser.getId(), request);

        // 修改密码成功后，通常不需要返回数据，只返回一个成功的消息即可
        return ResponseEntity.ok(ApiResponse.success("密码修改成功。"));
    }
}
