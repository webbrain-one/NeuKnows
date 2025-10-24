package com.neuknows.common.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 角色实体类
 * 对应数据库中的 t_role 表
 */
@Data // Lombok: 自动生成 getter, setter, toString, equals, hashCode
@Builder // Lombok: 构造者模式
@NoArgsConstructor // Lombok: 无参构造函数
@AllArgsConstructor // Lombok: 全参构造函数
@Entity // 标记这是一个JPA实体
@Table(name = "t_role") // 明确指定映射的数据库表名
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 主键自增策略
    @Column(name = "id")
    private Long id;

    @Column(name = "role_name", nullable = false, unique = true, length = 50)
    // 角色名称，如 ROLE_ADMIN, ROLE_STUDENT。遵循Spring Security的惯例。
    private String roleName;

    @Column(name = "role_desc", length = 255)
    // 角色描述，如 "管理员", "学生"
    private String roleDesc;

    @CreationTimestamp // 在实体创建时，自动设置该字段的值为当前时间
    @Column(name = "created_at", nullable = false, updatable = false)
    // 创建时间，updatable = false 表示该字段在更新时不会被改变
    private LocalDateTime createdAt;
}