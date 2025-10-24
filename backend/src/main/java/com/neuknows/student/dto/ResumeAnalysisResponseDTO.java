package com.neuknows.student.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeAnalysisResponseDTO {

    private int matchScore;
    private String summary;
    private List<StrengthDetailDTO> strengths;
    private List<WeaknessDetailDTO> weaknesses;
    private List<OptimizationSuggestionDTO> detailedSuggestions;
    private String sessionId;
}
