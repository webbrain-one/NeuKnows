package com.neuknows.teacher.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class SyllabusGenerationResponseDTO {

    private String courseName;
    private String courseDescription;
    private int totalHours;
    private List<WeeklyTopicDTO> weeklySchedule;
    private String sessionId;
}
