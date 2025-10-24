package com.neuknows.rag.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RagQueryRequest {

    @NotBlank(message = "问题不能为空")
    private String question;

    private String sessionId;

    /**
     * 【内部使用】由后端服务设置，用于精确控制向量检索范围，不在API中暴露。
     */
    @JsonIgnore // 确保这个字段不会被序列化到JSON中，也不会被客户端传入
    private String filterExpression;
}