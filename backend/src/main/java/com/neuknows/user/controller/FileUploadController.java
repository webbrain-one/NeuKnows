package com.neuknows.user.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.common.entity.User;
import com.neuknows.core.service.FileStorageService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class FileUploadController {

    private final FileStorageService fileStorageService;

    @PostMapping("/upload/avatar")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadAvatar(
            @RequestParam("avatar") MultipartFile file,
            @AuthenticationPrincipal User currentUser) {

        // 调用服务存储文件，并获取URL
        String fileUrl = fileStorageService.storeAvatar(file, currentUser.getUsername());

        // 将URL包装在Map中返回给前端
        Map<String, String> response = Map.of("avatarUrl", fileUrl);

        return ResponseEntity.ok(ApiResponse.success("头像上传成功", response));
    }
}
