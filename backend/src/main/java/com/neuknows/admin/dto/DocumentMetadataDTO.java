package com.neuknows.admin.dto;

import java.time.LocalDateTime;

import com.neuknows.common.entity.enums.ProcessingStatus;
import com.neuknows.common.entity.enums.SourceType;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DocumentMetadataDTO {
    private Long id;
    private String fileName;
    private SourceType sourceType;
    private String sourceName;
    private String topic;
    private String uploaderUsername;
    private ProcessingStatus processingStatus;
    private String errorMessage;
    private LocalDateTime createdAt;
}