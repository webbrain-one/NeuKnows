package com.neuknows.common.entity.enums;

/**
 * 用户账户状态枚举
 * 对应 t_user 表中的 status 字段
 * 0-禁用, 1-启用, 2-待激活/审核
 */
public enum AccountStatus {
    DISABLED,  // 0
    ENABLED,   // 1
    PENDING_VERIFICATION // 2
}