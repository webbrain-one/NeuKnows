package com.neuknows.admin.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.neuknows.admin.dto.UserDetailDTO;
import com.neuknows.admin.dto.UserSummaryDTO;
import com.neuknows.common.entity.Role;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.UserProfile;
import com.neuknows.common.entity.enums.AccountStatus;
import com.neuknows.common.exception.InvalidRequestException;
import com.neuknows.common.exception.ResourceNotFoundException; // 复用 UserService 的部分逻辑
import com.neuknows.common.repository.RoleRepository;
import com.neuknows.common.repository.UserRepository;
import com.neuknows.user.dto.ApiKeyConfigResponse;
import com.neuknows.user.dto.UserProfileDTO;
import com.neuknows.user.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserService userService; // 注入 UserService 以复用其已有功能

    @Transactional(readOnly = true)
    public Page<UserSummaryDTO> getAllUsers(Pageable pageable) {
        // V1 版本：先实现简单的分页查询，后续可添加动态查询条件
        Page<User> userPage = userRepository.findAll(pageable);
        return userPage.map(this::mapToUserSummaryDTO);
    }

    @Transactional(readOnly = true)
    public UserDetailDTO getUserDetails(Long userId) {
        User user = findUserById(userId);
        UserProfileDTO profileDTO = userService.getUserProfile(userId);
        List<ApiKeyConfigResponse> apiKeys = userService.getApiKeyConfigs(userId);

        return UserDetailDTO.builder()
                .basicInfo(mapToUserSummaryDTO(user))
                .profileInfo(profileDTO)
                .apiKeys(apiKeys)
                .build();
    }

    @Transactional
    public void updateUserRole(Long userId, Long newRoleId, Long adminId) {
        if (userId.equals(adminId)) {
            throw new InvalidRequestException("不允许修改自己的角色。");
        }

        User user = findUserById(userId);
        Role newRole = roleRepository.findById(newRoleId)
                .orElseThrow(() -> new ResourceNotFoundException("角色未找到，ID: " + newRoleId));

        user.setDefaultRole(newRole);
        
        UserProfile userProfile = user.getUserProfile();
        if(userProfile != null) {
            userProfile.setCurrentRole(newRole);
        }
        
        userRepository.save(user);
    }

    @Transactional
    public void updateUserStatus(Long userId, AccountStatus newStatus, Long adminId) {
        if (userId.equals(adminId)) {
            throw new InvalidRequestException("不允许修改自己的账户状态。");
        }
        User user = findUserById(userId);
        user.setStatus(newStatus);
        userRepository.save(user);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户未找到，ID: " + userId));
    }

    private UserSummaryDTO mapToUserSummaryDTO(User user) {
        return UserSummaryDTO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .roleName(user.getDefaultRole().getRoleName())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}