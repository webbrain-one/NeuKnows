package com.neuknows.teacher.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class QuestionGenerationResponseDTO {

    private List<GeneratedQuestionDTO> generatedQuestions;
    private String sessionId;
}
