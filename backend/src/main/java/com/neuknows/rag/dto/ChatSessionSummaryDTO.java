package com.neuknows.rag.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ChatSessionSummaryDTO {
    private String id;
    private String title;
    private LocalDateTime updatedAt;
}