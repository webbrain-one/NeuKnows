package com.neuknows.teacher.dto;

import lombok.Data;
import java.util.List;

@Data
public class QuestionGenerationRequestDTO {

    private String courseName;
    private List<String> knowledgePoints;
    private List<String> questionTypes; // e.g., ["SINGLE_CHOICE", "SHORT_ANSWER"]
    private int countPerType;
    private List<Long> personalDocumentIds; // For RAG-based generation
    private String sessionId;
}
