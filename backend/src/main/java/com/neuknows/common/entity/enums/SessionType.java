package com.neuknows.common.entity.enums;

/**
 * 聊天会话的类型枚举 用于区分不同的会话功能
 */
public enum SessionType {
    RAG_CHAT, // 普通的RAG知识库对话
    PHOTO_QA, // 拍照搜题问答
    RESUME_ANALYSIS, // 简历分析
    QUESTION_GEN, // 试题生成
    SYLLABUS_GEN, // 大纲生成
    ACADEMIC_QUERY // 学生专属教务问答
}
