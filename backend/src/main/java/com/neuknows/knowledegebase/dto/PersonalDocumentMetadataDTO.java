package com.neuknows.knowledegebase.dto;

import com.neuknows.common.entity.enums.ProcessingStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PersonalDocumentMetadataDTO {
    private Long id;
    private String fileName;
    private ProcessingStatus processingStatus;
    private String errorMessage;
    private LocalDateTime createdAt;
}