package com.neuknows.admin.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

// 每日API调用统计的 DTO
@Data
@Builder
public class DailyApiStatsDTO {

    private List<String> labels; // 日期 (e.g., "2023-10-26")
    private List<Long> data;     // 对应的调用次数
}
