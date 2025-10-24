package com.neuknows.common.exception;

/**
 * 在异步处理任务（如文档向量化）中发生的特定异常。
 * 这个异常通常不会向上抛出给API调用者，而是被捕获并用于记录错误状态。
 */
public class AsyncProcessingException extends RuntimeException {
    public AsyncProcessingException(String message) {
        super(message);
    }

    public AsyncProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}