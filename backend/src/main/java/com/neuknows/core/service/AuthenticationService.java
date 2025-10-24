package com.neuknows.core.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.neuknows.auth.dto.LoginRequest;
import com.neuknows.auth.dto.LoginResponse;
import com.neuknows.auth.dto.RegistrationRequest;
import com.neuknows.common.entity.Role;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.AccountStatus;
import com.neuknows.common.entity.enums.ApiFunctionType;
import com.neuknows.common.exception.ConflictException;
import com.neuknows.common.exception.ResourceNotFoundException;
import com.neuknows.common.repository.RoleRepository;
import com.neuknows.common.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ApiTrackingService apiTrackingService;

    // 默认游客角色名称
    private static final String DEFAULT_ROLE_NAME = "ROLE_VISITOR";

    @Transactional
    public User register(RegistrationRequest request) {
        // 1. 检查用户名或邮箱是否已存在
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("用户名 " + request.getUsername() + " 已被占用");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("邮箱 " + request.getEmail() + " 已被注册");
        }

        // 2. 查找默认角色（游客）
        Role defaultRole = roleRepository.findByRoleName(DEFAULT_ROLE_NAME)
                .orElseThrow(() -> new ResourceNotFoundException("系统基础角色 '" + DEFAULT_ROLE_NAME + "' 未找到"));

        // 3. 创建新用户实体
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword())) // 加密密码
                .defaultRole(defaultRole)
                .status(AccountStatus.ENABLED) // 注册后默认启用
                .build();

        // 4. 保存用户到数据库
        User savedUser = userRepository.save(user);

        // 5. 记录注册
        apiTrackingService.trackApiCall(savedUser.getId(), ApiFunctionType.LOGIN_REGISTER, null, true, "N/A");

        return savedUser;
    }

    public LoginResponse login(LoginRequest request) {
        // 1. 使用 Spring Security 的 AuthenticationManager 进行认证
        // 如果用户名或密码错误，它会抛出 AuthenticationException 异常
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        // 2. 如果认证成功，从数据库查找用户
        var user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("认证成功后无法在数据库中找到用户: " + request.getUsername() + "。可能存在数据不一致。"));

        // 3. 生成 JWT
        String jwtToken = jwtService.generateToken(user);

        // 4. 记录登录
        apiTrackingService.trackApiCall(user.getId(), ApiFunctionType.LOGIN_REGISTER, null, true, "N/A");

        // 5. 返回包含 Token 的响应
        return LoginResponse.builder()
                .accessToken(jwtToken)
                .build();
    }
}
