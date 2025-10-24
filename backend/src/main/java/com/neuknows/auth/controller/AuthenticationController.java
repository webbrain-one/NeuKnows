package com.neuknows.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.neuknows.auth.dto.LoginRequest;
import com.neuknows.auth.dto.LoginResponse;
import com.neuknows.auth.dto.RegistrationRequest;
import com.neuknows.common.dto.ApiResponse;
import com.neuknows.core.service.AuthenticationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> registerUser(@Valid @RequestBody RegistrationRequest registrationRequest) {
        // 我们可以在这里简单返回成功消息，或者返回一个更详细的用户 DTO（不含密码）
        // 稍后我们会添加全局异常处理器来捕获 service 抛出的异常
        authenticationService.register(registrationRequest);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("用户注册成功"));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> loginUser(@Valid @RequestBody LoginRequest loginRequest) {
        LoginResponse responseData = authenticationService.login(loginRequest);
        return ResponseEntity.ok(ApiResponse.success("登录成功", responseData));
    }
}