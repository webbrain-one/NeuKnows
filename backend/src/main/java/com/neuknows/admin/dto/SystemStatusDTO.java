package com.neuknows.admin.dto;

import java.util.Map;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SystemStatusDTO {
    // 用户相关统计
    private long totalUsers;
    private Map<String, Long> usersByRole; // e.g., {"ROLE_STUDENT": 120, "ROLE_TEACHER": 15}

    // 知识库相关统计
    private long totalPublicDocuments;
    private long totalPersonalDocuments; // (未来功能)
    private Map<String, Long> documentsByTopic; // e.g., {"选课": 10, "奖学金": 5}

    // 系统资源信息
    private long totalMemory; // in MB
    private long freeMemory;  // in MB
    private double cpuUsage;    // as a percentage, e.g., 0.75 for 75%
}