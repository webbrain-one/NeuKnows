package com.neuknows.common.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.VerificationData;
import com.neuknows.common.entity.enums.VerificationType;

@Repository
public interface VerificationDataRepository extends JpaRepository<VerificationData, Long> {

    /**
     * 根据认证类型、标识符（学号/工号）和姓名查找预置的认证数据。
     * 这是身份自动认证流程的核心查询方法。
     *
     * @param type 认证类型 (STUDENT 或 TEACHER)
     * @param identifier 标识符 (学号/工号)
     * @param name 真实姓名
     * @return 包含认证数据的 Optional 对象
     */
    Optional<VerificationData> findByVerificationTypeAndIdentifierValueAndFullName(
            VerificationType type, String identifier, String name);

    /**
     * 根据认证类型和标识符检查数据是否存在。
     * 这比 findBy... 更高效，因为它只返回 true/false，不查询完整对象。
     * @param type 认证类型
     * @param identifier 标识符
     * @return 如果存在则返回 true，否则返回 false
     */
    boolean existsByVerificationTypeAndIdentifierValue(VerificationType type, String identifier);
}