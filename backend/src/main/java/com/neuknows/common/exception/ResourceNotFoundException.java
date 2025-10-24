package com.neuknows.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// 当请求的资源不存在时抛出 (e.g., 用户、角色、文档)
@ResponseStatus(HttpStatus.NOT_FOUND) // 标记此异常对应 404 状态码
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}