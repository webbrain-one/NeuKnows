package com.neuknows.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// 当操作与现有数据冲突时抛出 (e.g., 用户名/邮箱已存在)
@ResponseStatus(HttpStatus.CONFLICT) // 标记此异常对应 409 状态码
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}