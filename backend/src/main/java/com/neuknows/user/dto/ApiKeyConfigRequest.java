package com.neuknows.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ApiKeyConfigRequest {
    @NotBlank(message = "提供商名称不能为空")
    private String providerName;

    @NotBlank(message = "API Key 不能为空")
    private String apiKey;

    private boolean isEnabled;

    @JsonProperty("isEnabled")
    public boolean isEnabled() {
        return this.isEnabled;
    }
}