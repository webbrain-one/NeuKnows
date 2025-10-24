package com.neuknows.visitor.service;

import com.neuknows.rag.dto.RagQueryRequest;
import com.neuknows.rag.dto.RagQueryResponse;
import com.neuknows.rag.service.RagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VisitorService {

    private final RagService ragService;

    /**
     * 为游客提供招生信息咨询服务。
     * 本质上是调用通用的公共知识库查询服务。
     *
     * @param request 包含问题的查询请求
     * @return RAG查询响应
     */
    public RagQueryResponse getAdmissionsInfo(RagQueryRequest request) {
        // 直接复用 RagService 的 queryPublic 方法
        return ragService.queryPublic(request);
    }
}