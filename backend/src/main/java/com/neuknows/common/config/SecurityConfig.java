package com.neuknows.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.neuknows.common.security.CustomAuthenticationEntryPoint;

import lombok.RequiredArgsConstructor;

/**
 * Spring Security 配置类 启用 Web 安全和方法级别的安全注解 (@EnableMethodSecurity)
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor // 自动为 final 字段注入依赖
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;

    // 定义无需认证即可访问的公共端点
    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/auth/**", // 认证相关接口 (注册、登录)
            "/api/v1/visitor/**", // 游客可访问接口
            "/api/v1/rag/public-query", // RAG 公开问答接口
            // --- 静态资源 ---
            "/avatars/**",
            "/qna-images/**",
            "/static/**",
            // --- Swagger / OpenAPI 文档相关接口 ---
            "/v3/api-docs/**", // OpenAPI v3 的 JSON 描述文件
            "/swagger-ui.html", // Swagger UI 页面
            "/swagger-ui/**" // Swagger UI 的静态资源 (css, js, etc.)
    };

    /**
     * 配置安全过滤链，定义 HTTP 请求的安全规则
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable) // 禁用 CSRF，因为我们使用无状态的 JWT
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(customAuthenticationEntryPoint))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll() // 允许公共端点访问
                        .anyRequest().authenticated() // 其他所有请求都需要认证
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)) // 设置为无状态会话，不创建和使用
                                                                                                              // HTTP
                                                                                                              // Session
                // Spring Boot 会根据我们提供的 UserDetailsService 和 PasswordEncoder 自动配置
                // AuthenticationProvider
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class); // 在 Spring Security
                                                                                             // 默认的用户名密码认证过滤器之前添加我们的 JWT
                                                                                             // 过滤器

        return http.build();
    }

    /**
     * 配置认证管理器。 负责处理用户认证请求，如用户名/密码验证。
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * 配置密码编码器。 使用 BCrypt 算法进行密码哈希，确保密码安全存储。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
