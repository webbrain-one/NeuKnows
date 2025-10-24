package com.neuknows.core.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.neuknows.auth.dto.LoginRequest;
import com.neuknows.auth.dto.LoginResponse;
import com.neuknows.auth.dto.RegistrationRequest;
import com.neuknows.common.entity.Role;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.AccountStatus;
import com.neuknows.common.exception.ConflictException;
import com.neuknows.common.exception.ResourceNotFoundException;
import com.neuknows.common.repository.RoleRepository;
import com.neuknows.common.repository.UserRepository;

/**
 * 针对 AuthenticationService 的单元测试类
 * 使用 Mockito 来模拟所有外部依赖（如 Repository, PasswordEncoder 等）
 */
@ExtendWith(MockitoExtension.class) // 启用 Mockito 扩展
class AuthenticationServiceTest {

    @Mock // 创建一个 Mock 对象
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks // 创建一个 AuthenticationService 实例，并将上面所有 @Mock 对象注入进去
    private AuthenticationService authenticationService;

    // --- Register 方法测试 ---

    @Test
    void register_shouldCreateAndReturnUser_whenDataIsValid() {
        // Arrange (准备数据和 Mock 行为)
        RegistrationRequest request = new RegistrationRequest("newUser", "new@test.com", "password123");
        Role visitorRole = Role.builder().id(1L).roleName("ROLE_VISITOR").build();

        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(roleRepository.findByRoleName("ROLE_VISITOR")).thenReturn(Optional.of(visitorRole));
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPassword");
        // 当调用 save 时，直接返回传入的 User 对象
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act (执行被测试的方法)
        User result = authenticationService.register(request);

        // Assert (验证结果)
        assertNotNull(result);
        assertEquals("newUser", result.getUsername());
        assertEquals("hashedPassword", result.getPasswordHash());
        assertEquals(AccountStatus.ENABLED, result.getStatus());
        assertEquals("ROLE_VISITOR", result.getDefaultRole().getRoleName());

        // 验证 userRepository.save 方法是否被以正确的参数调用了1次
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void register_shouldThrowConflictException_whenUsernameExists() {
        // Arrange
        RegistrationRequest request = new RegistrationRequest("existingUser", "new@test.com", "password123");
        when(userRepository.existsByUsername("existingUser")).thenReturn(true);

        // Act & Assert
        ConflictException exception = assertThrows(ConflictException.class, () -> {
            authenticationService.register(request);
        });

        assertEquals("用户名 existingUser 已被占用", exception.getMessage());
        // 验证 userRepository.save 方法从未被调用
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_shouldThrowResourceNotFoundException_whenRoleIsMissing() {
        // Arrange
        RegistrationRequest request = new RegistrationRequest("newUser", "new@test.com", "password123");
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(roleRepository.findByRoleName("ROLE_VISITOR")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> {
            authenticationService.register(request);
        });
    }

    // --- Login 方法测试 ---

    @Test
    void login_shouldReturnLoginResponse_whenCredentialsAreValid() {
        // Arrange
        LoginRequest request = new LoginRequest("testUser", "password");
        User user = User.builder().username("testUser").passwordHash("hashedPassword").build();

        // authenticationManager.authenticate 不会抛出异常，代表认证通过
        // userRepository 找到用户
        when(userRepository.findByUsername("testUser")).thenReturn(Optional.of(user));
        // jwtService 生成 token
        when(jwtService.generateToken(user)).thenReturn("fake-jwt-token");

        // Act
        LoginResponse result = authenticationService.login(request);

        // Assert
        assertNotNull(result);
        assertEquals("fake-jwt-token", result.getAccessToken());
        // 验证 authenticate 方法被调用了
        verify(authenticationManager, times(1)).authenticate(any());
    }

    @Test
    void login_shouldThrowBadCredentialsException_whenAuthFails() {
        // Arrange
        LoginRequest request = new LoginRequest("testUser", "wrongPassword");
        // 模拟认证管理器抛出异常
        doThrow(new BadCredentialsException("认证失败")).when(authenticationManager).authenticate(any());

        // Act & Assert
        assertThrows(BadCredentialsException.class, () -> {
            authenticationService.login(request);
        });

        // 验证因为认证失败，后续的 findByUsername 和 generateToken 都不会被调用
        verify(userRepository, never()).findByUsername(anyString());
        verify(jwtService, never()).generateToken(any());
    }
}