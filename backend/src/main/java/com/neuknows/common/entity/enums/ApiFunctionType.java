package com.neuknows.common.entity.enums;

/**
 * API 功能调用类型枚举 用于统计和分析不同功能的调用情况
 */
public enum ApiFunctionType {
    // 基础功能
    LOGIN_REGISTER("登录/注册"),
    // RAG 相关
    PUBLIC_QUERY("公开查询"),
    RAG_CHAT("知识库问答"), // 组合查询

    // 学生专属
    ACADEMIC_QUERY("教务问答"),
    PHOTO_QA("拍照搜题"),
    RESUME_ANALYSIS("简历分析"),
    // 教师专属
    QUESTION_GEN("试题生成"),
    SYLLABUS_GEN("大纲生成");

    private final String description;

    ApiFunctionType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
