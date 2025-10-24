package com.neuknows.student.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OptimizationSuggestionDTO {
    private String sectionToImprove;
    private String suggestion;
    private String exampleBefore;
    private String exampleAfter;
}