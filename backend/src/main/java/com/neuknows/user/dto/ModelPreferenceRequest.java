package com.neuknows.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ModelPreferenceRequest {

    @Size(max = 50, message = "提供商名称长度不能超过50个字符")
    private String providerName;

    @Size(max = 100, message = "模型名称长度不能超过100个字符")
    private String modelName;
}