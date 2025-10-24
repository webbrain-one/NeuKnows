package com.neuknows.user.dto;

import com.neuknows.common.entity.enums.VerificationType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CertificationRequest {

    @NotNull(message = "认证类型不能为空")
    private VerificationType identityType;

    @NotBlank(message = "学号或工号不能为空")
    private String identityNumber;

    @NotBlank(message = "真实姓名不能为空")
    private String realName;
}