package com.neuknows.common.entity.enums;

/**
 * 用户身份认证状态枚举
 * 对应 t_user_profile 表中的 certification_status 字段
 * 0-未认证, 1-认证中, 2-认证通过, 3-认证失败
 */
public enum CertificationStatus {
    NOT_CERTIFIED,  // 0
    PENDING,        // 1
    VERIFIED,       // 2
    FAILED          // 3
}