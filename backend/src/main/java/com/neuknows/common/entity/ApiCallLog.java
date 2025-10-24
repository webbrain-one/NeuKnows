package com.neuknows.common.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.neuknows.common.entity.enums.ApiFunctionType;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "t_api_call_log")
public class ApiCallLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 哪个用户调用的，对于游客或系统级调用可以为 null
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "api_function", nullable = false)
    private ApiFunctionType apiFunction;

    @Column(name = "session_id")
    private String sessionId; // 关联的会话ID

    @Column(name = "model_provider")
    private String modelProvider; // 使用的模型提供商 (e.g., SYSTEM_DEFAULT, GEMINI)

    @Column(name = "is_success", nullable = false)
    private boolean isSuccess;

    @CreationTimestamp
    @Column(name = "call_time", updatable = false)
    private LocalDateTime callTime;
}
