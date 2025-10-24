package com.neuknows.common.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.ApiCallLog;

@Repository
public interface ApiCallLogRepository extends JpaRepository<ApiCallLog, Long> {

    /**
     * 按功能类型统计在指定时间范围内的调用次数。
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return List<Object[]>，每个 Object[] 包含 [ApiFunctionType, Long (count)]
     */
    @Query("SELECT a.apiFunction, COUNT(a.id) FROM ApiCallLog a WHERE a.callTime BETWEEN :startTime AND :endTime GROUP BY a.apiFunction")
    List<Object[]> countCallsByFunction(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * 按天统计在指定时间范围内的总调用次数。 注意: CAST(a.callTime AS DATE)
     * 在不同数据库中可能语法不同，H2/PostgreSQL/MySQL支持。
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return List<Object[]>，每个 Object[] 包含 [LocalDate, Long (count)]
     */
    @Query("SELECT CAST(a.callTime AS DATE) as callDate, COUNT(a.id) FROM ApiCallLog a WHERE a.callTime BETWEEN :startTime AND :endTime GROUP BY callDate ORDER BY callDate ASC")
    List<Object[]> countCallsByDay(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}
