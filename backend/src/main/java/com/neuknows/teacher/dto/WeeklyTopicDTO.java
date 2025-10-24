package com.neuknows.teacher.dto;

import lombok.Data;
import java.util.List;

@Data
public class WeeklyTopicDTO {
    private int weekNumber;
    private String topicTitle;
    private List<String> learningObjectives;
    private String assignments;
}