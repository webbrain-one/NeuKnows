package com.neuknows.common.entity.enums;

/**
 * 个人文档的分类枚举
 * 用于区分普通文档、教务文档、简历等，以便进行不同的处理。
 */
public enum DocumentCategory {
    GENERAL,           // 普通的个人知识库文档
    ACADEMIC_RECORDS,  // 学生的教务信息文档（如成绩单、课表）
    RESUME             // 用户的简历文档（为未来功能预留）
}