package com.neuknows.teacher.dto;

import lombok.Data;
import java.util.List;

@Data
public class SyllabusGenerationRequestDTO {

    private String courseName;
    private int courseHours;
    private String targetAudience;
    private List<String> keyTopics;
    private String sessionId;
}
