package com.neuknows.user.dto;

import com.neuknows.common.entity.enums.CertificationStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserProfileDTO {

    private String username;
    private String email;
    private String role; // e.g., "学生", "教师"
    private CertificationStatus certificationStatus;
    private String realName;
    private String gender;
    private String department;
    private String studentType;
    private String studentId;
    private String teacherId;
    private String avatarUrl;
    private String preferredProvider;
    private String preferredModelName;
}
