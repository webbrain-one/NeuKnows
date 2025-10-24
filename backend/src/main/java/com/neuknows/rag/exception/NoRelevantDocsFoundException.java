package com.neuknows.rag.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class NoRelevantDocsFoundException extends RuntimeException {
    public NoRelevantDocsFoundException(String message) {
        super(message);
    }
}