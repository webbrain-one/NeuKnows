package com.neuknows.rag.controller;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.common.entity.User;
import com.neuknows.rag.dto.ChatSessionDetailDTO;
import com.neuknows.rag.dto.ChatSessionSummaryDTO;
import com.neuknows.rag.service.ChatSessionService;
import com.neuknows.rag.dto.RenameSessionRequestDTO;

import jakarta.validation.Valid;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()") // 整个控制器都需要认证
public class ChatSessionController {

    private final ChatSessionService chatSessionService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ChatSessionSummaryDTO>>> getMySessions(
            @AuthenticationPrincipal User currentUser) {
        List<ChatSessionSummaryDTO> sessions = chatSessionService.getUserSessions(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("会话列表获取成功", sessions));
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<ChatSessionDetailDTO>> getSessionDetails(
            @PathVariable String sessionId,
            @AuthenticationPrincipal User currentUser) {
        ChatSessionDetailDTO sessionDetail = chatSessionService.getSessionDetails(sessionId, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("会话详情获取成功", sessionDetail));
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<Void>> deleteSession(
            @PathVariable String sessionId,
            @AuthenticationPrincipal User currentUser) {
        chatSessionService.deleteSession(sessionId, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("会话删除成功"));
    }

    @PutMapping("/{sessionId}/title")
    public ResponseEntity<ApiResponse<Void>> renameSessionTitle(
            @PathVariable String sessionId,
            @Valid @RequestBody RenameSessionRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        chatSessionService.renameSession(sessionId, request.getNewTitle(), currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("会话标题更新成功"));
    }
}
