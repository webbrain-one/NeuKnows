package com.neuknows.admin.dto;

import com.neuknows.common.entity.enums.AccountStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserStatusRequestDTO {
    @NotNull(message = "新状态不能为空")
    private AccountStatus newStatus;
}