package com.neuknows.admin.dto;

import lombok.Builder;
import lombok.Data;
import java.util.Map;

// 一个总的 DTO，方便前端一次性获取所有仪表盘数据
@Data
@Builder
public class DashboardStatsDTO {

    private SystemStatusDTO systemStatus;
    private Map<String, Long> apiCallsByFunction; // key: 功能描述, value: 次数
    private DailyApiStatsDTO dailyApiCalls;
}
