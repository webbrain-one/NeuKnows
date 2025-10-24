package com.neuknows.admin.dto;

import java.time.LocalDateTime;

import com.neuknows.common.entity.enums.AccountStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserSummaryDTO {
    private Long userId;
    private String username;
    private String email;
    private String roleName;
    private AccountStatus status;
    private LocalDateTime createdAt;
}