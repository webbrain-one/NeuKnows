package com.neuknows.common.entity;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.neuknows.common.entity.enums.AccountStatus;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;



/**
 * 用户实体类
 * 对应数据库中的 t_user 表
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "t_user", uniqueConstraints = {
    @UniqueConstraint(columnNames = "username"),
    @UniqueConstraint(columnNames = "email")
})
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false)
    // 存储加密后的密码，绝不能是明文
    private String passwordHash;

    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @Enumerated(EnumType.ORDINAL) // 指定枚举存储为序数 (0, 1, 2...)
    @Column(name = "status", nullable = false)
    // 账户状态，使用我们创建的枚举类型
    private AccountStatus status;

    @ManyToOne(fetch = FetchType.EAGER) // 多对一关系，EAGER表示加载User时立即加载Role
    @JoinColumn(name = "default_role_id") // 指定外键列
    // 用户注册时的默认角色（如游客），在身份认证后会被更新
    private Role defaultRole;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp // 在实体更新时，自动设置该字段的值为当前时间
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private UserProfile userProfile;

    // --- 实现 UserDetails 接口的方法 ---

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // 返回用户的角色权限。我们这里使用 defaultRole。
        // Spring Security 要求角色名以 "ROLE_" 开头，我们在数据库设计时已遵循。
        return List.of(new SimpleGrantedAuthority(defaultRole.getRoleName()));
    }

    @Override
    public String getPassword() {
        // 返回加密后的密码
        return this.passwordHash;
    }

    @Override
    public boolean isAccountNonExpired() {
        // 账户是否未过期，我们这里简化为 true
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        // 账户是否未锁定，我们用 status 字段来判断
        return this.status != AccountStatus.DISABLED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        // 凭证（密码）是否未过期，简化为 true
        return true;
    }

    @Override
    public boolean isEnabled() {
        // 账户是否启用
        return this.status == AccountStatus.ENABLED;
    }
}