package com.neuknows.admin.dto;

import java.util.List;

import com.neuknows.user.dto.ApiKeyConfigResponse;
import com.neuknows.user.dto.UserProfileDTO;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserDetailDTO {
    // 基础信息，来自 UserSummaryDTO
    private UserSummaryDTO basicInfo;
    // 详细资料，来自 UserProfileDTO
    private UserProfileDTO profileInfo;
    // API Key 配置列表
    private List<ApiKeyConfigResponse> apiKeys;
}