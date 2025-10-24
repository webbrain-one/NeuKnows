package com.neuknows.auth.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mockito;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neuknows.auth.dto.LoginRequest;
import com.neuknows.auth.dto.LoginResponse;
import com.neuknows.auth.dto.RegistrationRequest;
import com.neuknows.common.config.SecurityConfig;
import com.neuknows.common.exception.ConflictException;
import com.neuknows.common.exception.GlobalExceptionHandler;
import com.neuknows.common.security.CustomAuthenticationEntryPoint;
import com.neuknows.core.service.AuthenticationService;
import com.neuknows.core.service.JwtService;

// 【修改】只导入必要的配置
@WebMvcTest(AuthenticationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthenticationControllerTest {

    // 【修改】测试配置现在需要提供更多 SecurityConfig 所需的依赖
    @TestConfiguration
    static class ControllerTestConfig {
        @Bean
        public AuthenticationService authenticationService() {
            return Mockito.mock(AuthenticationService.class);
        }

        @Bean
        public JwtService jwtService() {
            return Mockito.mock(JwtService.class);
        }

        // SecurityConfig 依赖 UserDetailsService，我们必须提供一个 Mock
        @Bean
        public UserDetailsService userDetailsService() {
            return Mockito.mock(UserDetailsService.class);
        }

        // SecurityConfig 依赖 CustomAuthenticationEntryPoint，我们也提供它
        // 注意它依赖 ObjectMapper，但 Spring Boot 会在测试环境中自动提供 ObjectMapper
        @Bean
        public CustomAuthenticationEntryPoint customAuthenticationEntryPoint(ObjectMapper objectMapper) {
            return new CustomAuthenticationEntryPoint(objectMapper);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        Mockito.reset(authenticationService);
    }


    // --- 所有 @Test 方法保持不变，这里为了简洁省略，请保留您原来的 @Test 方法 ---
    // whenRegisterUser_withValidData_thenReturnsCreated()
    // whenRegisterUser_withExistingUsername_thenReturnsConflict()
    // whenLoginUser_withValidCredentials_thenReturnsOkWithToken()
    // whenLoginUser_withInvalidCredentials_thenReturnsUnauthorized()

    // 为了完整性，我将其中一个测试方法放在这里作为示例
    @Test
    void whenLoginUser_withValidCredentials_thenReturnsOkWithToken() throws Exception {
        // Arrange
        LoginRequest request = new LoginRequest("testuser", "password123");
        LoginResponse loginResponse = LoginResponse.builder().accessToken("dummy-jwt-token").build();
        when(authenticationService.login(any(LoginRequest.class))).thenReturn(loginResponse);

        // Act & Assert
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("登录成功"))
                .andExpect(jsonPath("$.data.accessToken").value("dummy-jwt-token"));
    }
    
    // 把所有4个测试方法都放回来，确保完整
    @Test
    void whenRegisterUser_withValidData_thenReturnsCreated() throws Exception {
        RegistrationRequest request = new RegistrationRequest("testuser", "test@example.com", "password123");
        // 【核心修正】
        // register 方法返回一个 User 对象，我们必须使用 when(...).thenReturn(...)
        // 即使 Controller 中没有使用这个返回值，我们也必须正确地 mock 它。
        // 我们可以让它返回 null 或者一个虚拟的 User 对象。
        when(authenticationService.register(any(RegistrationRequest.class))).thenReturn(null);

        // Act & Assert
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("用户注册成功"));
    }

    @Test
    void whenRegisterUser_withExistingUsername_thenReturnsConflict() throws Exception {
        RegistrationRequest request = new RegistrationRequest("existinguser", "test@example.com", "password123");
        doThrow(new ConflictException("用户名 existinguser 已被占用"))
                .when(authenticationService).register(any(RegistrationRequest.class));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("用户名 existinguser 已被占用"));
    }

    @Test
    void whenLoginUser_withInvalidCredentials_thenReturnsUnauthorized() throws Exception {
        LoginRequest request = new LoginRequest("testuser", "wrongpassword");
        when(authenticationService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("用户名或密码错误"));
        
        // 注意：AuthenticationException 会被我们的 CustomAuthenticationEntryPoint 捕获
        // 而不是 GlobalExceptionHandler，这是 Spring Security 的流程
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("认证失败: 用户名或密码错误"));
    }

}