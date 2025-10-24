package com.neuknows.visitor.controller;

import com.neuknows.common.dto.ApiResponse;
import com.neuknows.rag.dto.RagQueryRequest;
import com.neuknows.rag.dto.RagQueryResponse;
import com.neuknows.visitor.service.VisitorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/visitor")
@RequiredArgsConstructor
public class VisitorController {

    private final VisitorService visitorService;

    /**
     * 招生智能咨询接口
     * @param request 包含问题的请求体
     * @return 包含AI回答和来源的响应体
     */
    @PostMapping("/admissions-query")
    public ResponseEntity<ApiResponse<RagQueryResponse>> queryAdmissionsInfo(
            @Valid @RequestBody RagQueryRequest request) {
        RagQueryResponse response = visitorService.getAdmissionsInfo(request);
        return ResponseEntity.ok(ApiResponse.success("查询成功", response));
    }
}