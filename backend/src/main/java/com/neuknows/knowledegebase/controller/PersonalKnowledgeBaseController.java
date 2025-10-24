package com.neuknows.knowledegebase.controller;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.common.entity.User;
import com.neuknows.knowledegebase.dto.PersonalDocumentMetadataDTO;
import com.neuknows.knowledegebase.service.PersonalKnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/personal-kb")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()") // 整个控制器下的接口都需要认证
public class PersonalKnowledgeBaseController {

    private final PersonalKnowledgeBaseService personalKnowledgeBaseService;

    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<PersonalDocumentMetadataDTO>> uploadPersonalDocument(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User currentUser) {

        PersonalDocumentMetadataDTO metadata = personalKnowledgeBaseService.storeAndInitiateProcessing(file, currentUser);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success("文件已接收，开始后台处理", metadata));
    }

    @GetMapping("/documents")
    public ResponseEntity<ApiResponse<Page<PersonalDocumentMetadataDTO>>> getMyDocuments(
            @AuthenticationPrincipal User currentUser,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {

        Page<PersonalDocumentMetadataDTO> documents = personalKnowledgeBaseService.getMyDocuments(currentUser.getId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("个人文档列表获取成功", documents));
    }

    @DeleteMapping("/documents/{docId}")
    public ResponseEntity<ApiResponse<Void>> deleteMyDocument(
            @PathVariable Long docId,
            @AuthenticationPrincipal User currentUser) {

        personalKnowledgeBaseService.deleteMyDocument(docId, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("文档已成功删除"));
    }
}