package com.neuknows.admin.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.admin.dto.DashboardStatsDTO;
import com.neuknows.admin.dto.DocumentMetadataDTO;
import com.neuknows.admin.dto.UpdateUserRoleRequestDTO;
import com.neuknows.admin.dto.UpdateUserStatusRequestDTO;
import com.neuknows.admin.dto.UploadResultDTO;
import com.neuknows.admin.dto.UserDetailDTO;
import com.neuknows.admin.dto.UserSummaryDTO;
import com.neuknows.admin.service.AdminKnowledgeBaseService;
import com.neuknows.admin.service.AdminUserService;
import com.neuknows.admin.service.AdminVerificationService;
import com.neuknows.common.dto.ApiResponse;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.SourceType;
import com.neuknows.admin.service.AdminSystemMetricService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminUserService adminUserService;
    private final AdminVerificationService adminVerificationService;
    private final AdminKnowledgeBaseService adminKnowledgeBaseService;
    private final AdminSystemMetricService adminSystemMetricService;

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<Page<UserSummaryDTO>>> getUsers(
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        Page<UserSummaryDTO> users = adminUserService.getAllUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success("用户列表获取成功", users));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<UserDetailDTO>> getUserById(@PathVariable Long userId) {
        UserDetailDTO userDetail = adminUserService.getUserDetails(userId);
        return ResponseEntity.ok(ApiResponse.success("用户详情获取成功", userDetail));
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<ApiResponse<Void>> updateUserRole(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserRoleRequestDTO request,
            @AuthenticationPrincipal User admin) {
        adminUserService.updateUserRole(userId, request.getNewRoleId(), admin.getId());
        return ResponseEntity.ok(ApiResponse.success("用户角色更新成功"));
    }

    @PutMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<Void>> updateUserStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserStatusRequestDTO request,
            @AuthenticationPrincipal User admin) {
        adminUserService.updateUserStatus(userId, request.getNewStatus(), admin.getId());
        return ResponseEntity.ok(ApiResponse.success("用户状态更新成功"));
    }

    /**
     * 上传用于身份认证的名单文件 (CSV)
     *
     * @param file 上传的文件
     * @param admin 当前操作的管理员
     * @return 上传处理结果的统计信息
     */
    @PostMapping("/verification-data/upload")
    public ResponseEntity<ApiResponse<UploadResultDTO>> uploadVerificationData(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User admin) {
        UploadResultDTO result = adminVerificationService.processVerificationFileUpload(file, admin);
        return ResponseEntity.ok(ApiResponse.success("文件处理完成", result));
    }

    @PostMapping("/knowledge-base/upload")
    public ResponseEntity<ApiResponse<DocumentMetadataDTO>> uploadPublicDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("sourceType") SourceType sourceType,
            @RequestParam("sourceName") String sourceName,
            @RequestParam("topic") String topic,
            @AuthenticationPrincipal User admin) {

DocumentMetadataDTO metadata = adminKnowledgeBaseService.storeAndInitiateProcessing(file, sourceType, sourceName, topic, admin);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success("文件已接收，开始后台处理", metadata));
    }

    // 获取公共知识库文档列表
    @GetMapping("/knowledge-base/documents")
    public ResponseEntity<ApiResponse<Page<DocumentMetadataDTO>>> getPublicDocuments(@PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        Page<DocumentMetadataDTO> documents = adminKnowledgeBaseService.getAllDocuments(pageable);
        return ResponseEntity.ok(ApiResponse.success("文档列表获取成功", documents));
    }

    // 删除一个公共知识库文档
    @DeleteMapping("/knowledge-base/documents/{docId}")
    public ResponseEntity<ApiResponse<Void>> deletePublicDocument(@PathVariable Long docId) {
        adminKnowledgeBaseService.deleteDocument(docId);
        return ResponseEntity.ok(ApiResponse.success("文档已成功删除"));
    }

    // 获取系统当前状态和关键指标 (修改此方法)
    @GetMapping("/system/dashboard-stats")
    public ResponseEntity<ApiResponse<DashboardStatsDTO>> getDashboardStats() {
        DashboardStatsDTO stats = adminSystemMetricService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success("仪表盘数据获取成功", stats));
    }
}
