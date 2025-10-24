package com.neuknows.admin.service;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.OperatingSystemMXBean;
import java.util.Map;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.neuknows.admin.dto.SystemStatusDTO;
import com.neuknows.common.repository.PublicDocumentRepository;
import com.neuknows.common.repository.UserRepository;
import com.neuknows.admin.dto.DailyApiStatsDTO;
import com.neuknows.admin.dto.DashboardStatsDTO;
import com.neuknows.common.entity.enums.ApiFunctionType;
import com.neuknows.common.repository.ApiCallLogRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminSystemMetricService {

    private final UserRepository userRepository;
    private final PublicDocumentRepository publicDocumentRepository;
    private final ApiCallLogRepository apiCallLogRepository;

    @Transactional(readOnly = true)
    private SystemStatusDTO getSystemStatus() {
        // 用户统计
        long totalUsers = userRepository.count();
        Map<String, Long> usersByRole = userRepository.findAll().stream()
                .collect(Collectors.groupingBy(user -> user.getDefaultRole().getRoleName(), Collectors.counting()));

        // 文档统计
        long totalPublicDocuments = publicDocumentRepository.count();
        Map<String, Long> documentsByTopic = publicDocumentRepository.findAll().stream()
                .collect(Collectors.groupingBy(doc -> doc.getTopic(), Collectors.counting()));

        // 系统资源统计
        MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
        long totalMemory = memoryMXBean.getHeapMemoryUsage().getMax() / (1024 * 1024); // MB
        long usedMemory = memoryMXBean.getHeapMemoryUsage().getUsed() / (1024 * 1024); // MB

        // 注意：getSystemCpuLoad() 在某些JVM或OS上可能返回-1
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        double cpuUsage = osBean instanceof com.sun.management.OperatingSystemMXBean
                ? ((com.sun.management.OperatingSystemMXBean) osBean).getProcessCpuLoad() * 100 : -1.0;

        return SystemStatusDTO.builder()
                .totalUsers(totalUsers)
                .usersByRole(usersByRole)
                .totalPublicDocuments(totalPublicDocuments)
                .totalPersonalDocuments(0L) // 占位符
                .documentsByTopic(documentsByTopic)
                .totalMemory(totalMemory)
                .freeMemory(totalMemory - usedMemory)
                .cpuUsage(cpuUsage)
                .build();
    }

    @Transactional(readOnly = true)
    public DashboardStatsDTO getDashboardStats() {
        // 1. 获取现有系统状态
        SystemStatusDTO systemStatus = getSystemStatus();

        // 2. 获取过去30天按功能分类的API调用情况
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        Map<String, Long> apiCallsByFunction = getApiCallStatsByFunction(thirtyDaysAgo);

        // 3. 获取过去7天每日API调用趋势
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        DailyApiStatsDTO dailyApiCalls = getDailyApiCallStats(sevenDaysAgo);

        return DashboardStatsDTO.builder()
                .systemStatus(systemStatus)
                .apiCallsByFunction(apiCallsByFunction)
                .dailyApiCalls(dailyApiCalls)
                .build();
    }

    private Map<String, Long> getApiCallStatsByFunction(LocalDateTime startTime) {
        return apiCallLogRepository.countCallsByFunction(startTime, LocalDateTime.now())
                .stream()
                .collect(Collectors.toMap(
                        // 使用枚举的描述作为 Map 的 Key
                        result -> ((ApiFunctionType) result[0]).getDescription(),
                        result -> (Long) result[1]
                ));
    }

    private DailyApiStatsDTO getDailyApiCallStats(LocalDateTime startTime) {
        List<Object[]> results = apiCallLogRepository.countCallsByDay(startTime, LocalDateTime.now());
        Map<LocalDate, Long> countsByDate = results.stream()
                .collect(Collectors.toMap(
                        result -> ((java.sql.Date) result[0]).toLocalDate(),
                        result -> (Long) result[1]
                ));

        long days = java.time.temporal.ChronoUnit.DAYS.between(startTime.toLocalDate(), LocalDate.now()) + 1;

        List<String> labels = IntStream.range(0, (int) days)
                .mapToObj(i -> startTime.toLocalDate().plusDays(i))
                .map(date -> date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")))
                .collect(Collectors.toList());

        List<Long> data = labels.stream()
                .map(label -> countsByDate.getOrDefault(LocalDate.parse(label), 0L))
                .collect(Collectors.toList());

        return DailyApiStatsDTO.builder().labels(labels).data(data).build();
    }
}
