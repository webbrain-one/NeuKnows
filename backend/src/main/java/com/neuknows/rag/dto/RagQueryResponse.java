package com.neuknows.rag.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) // 如果sessionId为null则不返回
public class RagQueryResponse {
    private String answer;
    private List<SourceDTO> sources;
    private String sessionId;
}