package com.neuknows.student.dto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Data
public class ResumeAnalysisRequestDTO {

    // 这两个字段由 Controller 层设置，不在JSON body中
    @JsonIgnore
    private MultipartFile resumeFile;
    @JsonIgnore
    private String resumeText;

    private String jobDescription;
    private String sessionId; // 可选的会话ID
}
