package com.neuknows.core.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.neuknows.common.config.AsyncConfig;
import com.neuknows.common.entity.ApiCallLog;
import com.neuknows.common.entity.User;
import com.neuknows.common.entity.enums.ApiFunctionType;
import com.neuknows.common.repository.ApiCallLogRepository;
import com.neuknows.common.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApiTrackingService {

    private final ApiCallLogRepository apiCallLogRepository;
    private final UserRepository userRepository; // 用于处理用户ID

    @Async(AsyncConfig.VECTOR_TASK_EXECUTOR) // 复用现有的线程池
    public void trackApiCall(Long userId, ApiFunctionType functionType, String sessionId, boolean isSuccess, String modelProvider) {
        try {
            User user = (userId != null) ? userRepository.findById(userId).orElse(null) : null;

            ApiCallLog logEntry = ApiCallLog.builder()
                    .user(user)
                    .apiFunction(functionType)
                    .sessionId(sessionId)
                    .isSuccess(isSuccess)
                    .modelProvider(modelProvider)
                    .build();

            apiCallLogRepository.save(logEntry);
        } catch (Exception e) {
            log.error("异步记录API调用日志失败: {}", e.getMessage(), e);
        }
    }
}
