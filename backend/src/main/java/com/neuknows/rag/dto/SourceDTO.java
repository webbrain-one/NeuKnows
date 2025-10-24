package com.neuknows.rag.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SourceDTO {
    private Long documentId;
    private String sourceName; // e.g., "学生手册2025版"
    private String topic;      // e.g., "选课"
    private String content;    // 检索到的具体文本片段
}