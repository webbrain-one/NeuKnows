package com.neuknows.teacher.dto;

import lombok.Data;
import java.util.List;

@Data
public class GeneratedQuestionDTO {
    private String type;
    private String stem;
    private List<String> options;
    private String answer;
    private String analysis;
}