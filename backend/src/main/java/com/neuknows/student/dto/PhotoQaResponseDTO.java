package com.neuknows.student.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) // 如果 recognizedText 为 null 则不返回
public class PhotoQaResponseDTO {
    private String answer;
    private String recognizedText;
    private String sessionId;
}