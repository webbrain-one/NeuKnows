package com.neuknows.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一的 API 成功响应体封装类
 * @param <T> 实际业务数据的类型
 */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL) // 关键注解：如果字段为null，则不参与序列化
public class ApiResponse<T> {

    private boolean success = true;
    private String message;
    private T data;

    // 私有构造函数，强制使用静态工厂方法创建实例
    private ApiResponse(String message, T data) {
        this.message = message;
        this.data = data;
    }

    // --- 静态工厂方法，提供多种便捷的创建方式 ---

    /**
     * 创建一个只包含成功消息的响应 (无数据)
     * @param message 成功消息
     * @return ApiResponse 实例
     */
    public static <T> ApiResponse<T> success(String message) {
        return new ApiResponse<>(message, null);
    }

    /**
     * 创建一个包含数据和默认成功消息的响应
     * @param data 业务数据
     * @return ApiResponse 实例
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("操作成功", data);
    }

    /**
     * 创建一个包含自定义消息和数据的响应
     * @param message 自定义成功消息
     * @param data 业务数据
     * @return ApiResponse 实例
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(message, data);
    }
}