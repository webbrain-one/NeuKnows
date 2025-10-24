package com.neuknows.common.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.neuknows.common.entity.enums.Gender;
import com.neuknows.common.entity.enums.StudentType;
import com.neuknows.common.entity.enums.VerificationType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
// 确保在同一种认证类型下，标识符（学号/工号）是唯一的
@Table(name = "t_verification_data", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"verification_type", "identifier_value"})
})
public class VerificationData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING) // 存储为字符串 "STUDENT", "TEACHER"，更具可读性
    @Column(name = "verification_type", nullable = false, length = 20)
    private VerificationType verificationType;

    @Column(name = "identifier_value", nullable = false, length = 100)
    private String identifierValue; // 学号或工号

    @Column(name = "full_name", length = 100)
    private String fullName; // 真实姓名，用于辅助验证

    @Enumerated(EnumType.STRING)
    @Column(name = "gender")
    private Gender gender;

    @Column(name = "department", length = 100)
    private String department;

    @Enumerated(EnumType.STRING)
    @Column(name = "student_type")
    private StudentType studentType;

    @Column(name = "is_used", nullable = false)
    @Builder.Default
    private boolean isUsed = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "used_by_user_id") // 允许为null
    private User usedByUser; // 记录是被哪个用户认证使用的

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploader_id") // 允许为null
    private User uploader; // 上传这份数据的管理员

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;
}
