package com.neuknows.common.exception;

import org.springframework.http.HttpStatus;

public class AiServiceException extends RuntimeException {
    private final HttpStatus httpStatus;

    public AiServiceException(String message, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public AiServiceException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}