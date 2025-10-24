package com.neuknows.admin.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserRoleRequestDTO {
    @NotNull(message = "新角色ID不能为空")
    private Long newRoleId;
}