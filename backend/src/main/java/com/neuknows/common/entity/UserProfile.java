package com.neuknows.common.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import com.neuknows.common.entity.enums.CertificationStatus;
import com.neuknows.common.entity.enums.Gender;
import com.neuknows.common.entity.enums.StudentType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "t_user_profile")
public class UserProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId // 关键注解：将该实体的ID映射到关联的 User 实体的ID
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "real_name", length = 50)
    private String realName;

    @Column(name = "student_id", length = 50)
    private String studentId;

    @Column(name = "teacher_id", length = 50)
    private String teacherId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "current_role_id") // 此处不应为 NOT NULL，因为游客没有认证后的角色
    private Role currentRole; // 用户当前认证后的核心角色

    @Column(name = "department", length = 100)
    private String department;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender")
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "student_type")
    private StudentType studentType;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Enumerated(EnumType.ORDINAL)
    @Column(name = "certification_status", nullable = false)
    @Builder.Default
    private CertificationStatus certificationStatus = CertificationStatus.NOT_CERTIFIED;

    @Column(name = "certification_info", columnDefinition = "TEXT")
    private String certificationInfo;

    @Column(name = "preferred_provider", length = 50)
    private String preferredProvider; // e.g., "GEMINI", "OPENAI"

    @Column(name = "preferred_model_name", length = 100)
    private String preferredModelName; // e.g., "gemini-1.5-pro-latest", "gpt-4o"

    @UpdateTimestamp // 每次更新时自动更新时间戳
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;
}
