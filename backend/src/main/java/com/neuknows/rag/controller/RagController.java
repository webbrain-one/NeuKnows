package com.neuknows.rag.controller;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.rag.dto.RagQueryRequest;
import com.neuknows.rag.dto.RagQueryResponse;
import com.neuknows.rag.service.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.neuknows.common.entity.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;


@RestController
@RequestMapping("/api/v1/rag")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;

    @PostMapping("/public-query")
    public ResponseEntity<ApiResponse<RagQueryResponse>> queryPublicKnowledgeBase(
            @Valid @RequestBody RagQueryRequest request) {
        
        RagQueryResponse mockResponse = ragService.queryPublic(request);


        return ResponseEntity.ok(ApiResponse.success("查询成功", mockResponse));
    }

    @PostMapping("/query") // 需要认证
    public ResponseEntity<ApiResponse<RagQueryResponse>> queryCombinedKnowledgeBase(
            @Valid @RequestBody RagQueryRequest request,
            @AuthenticationPrincipal User currentUser) {
        RagQueryResponse response = ragService.queryCombined(request, currentUser);
        return ResponseEntity.ok(ApiResponse.success("查询成功", response));
    }
}