// /src/types/api.d.ts

// IMPORTANT: This file defines the TypeScript interfaces for API DTOs.
// It helps with type checking and autocompletion in the frontend.
// Ensure these definitions accurately reflect the backend's data structures.

// --- 模块 1: Auth (认证) ---
export interface RegistrationRequest {
  username: string;
  email: string;
  password: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: "Bearer";
}

export interface UserProfileDTO {
  username: string;
  email: string;
  role: string; // "游客", "学生", "教师", "管理员"
  certificationStatus: "NOT_CERTIFIED" | "PENDING" | "VERIFIED" | "FAILED";
  realName?: string;
  studentId?: string;
  teacherId?: string;
  avatarUrl?: string; // 用户头像URL

  preferredProvider?: string | null; // 用户偏好的提供商，可能为 null
  preferredModelName?: string | null; // 用户偏好的模型，可能为 null
  gender?: string;
  department?: string;
  studentType?: string;
}

export interface CertificationRequest {
  identityType: "STUDENT" | "TEACHER";
  identityNumber: string;
  realName: string;
}

// API Key 配置响应 (用于获取列表和单个配置)
export interface ApiKeyConfigResponse {
  providerName: string; // 提供商名称，如"OPENAI", "GEMINI"
  isEnabled: boolean;   // 是否启用
  updatedAt: string;    // 更新时间
}

// API Key 配置请求 (用于保存/更新)
export interface ApiKeyConfigRequest {
  providerName: string; // 提供商名称
  apiKey?: string;      // API Key 字符串(可选，如果只是启用/禁用，可不传)
  isEnabled: boolean;   // 是否启用
}

// --- 模块 3: Personal Knowledge Base (个人知识库) ---
export interface PersonalDocumentMetadataDTO {
  id: number;
  fileName: string;
  processingStatus: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
  errorMessage?: string;
  createdAt: string;
  isDeleting?: boolean;
  sourceType?: string; // 例如 "UNOFFICIAL" (个人文档), "OFFICIAL" (公共文档)
}

// --- 模块 4: Student Services (学生专属服务) ---
// 学生教务文件元数据DTO (结构同个人文档)
export type AcademicRecordMetadataDTO = PersonalDocumentMetadataDTO;

export interface RagQueryRequest {
  question: string;
  sessionId?: string; // 可选，用于多轮对话
}

export interface RagQueryResponse {
  answer: string;
  sources: SourceDTO[]; // RAG来源信息
  sessionId: string;
}

export interface PhotoQaResponseDTO {
  answer: string;
  sessionId: string; // 拍照搜题也会返回 sessionId，方便追踪
}

export interface ResumeAnalysisResponseDTO {
  matchScore: number;
  summary: string;
  strengths: { area: string; analysis: string; }[];
  weaknesses: { area:string; analysis: string; }[];
  detailedSuggestions: {
    sectionToImprove: string;
    suggestion: string;
    exampleBefore: string;
    exampleAfter: string;
  }[];
  sessionId?: string; // 简历分析也返回 sessionId
}

// --- 模块 5: Teacher Services (教师专属服务) ---

// 试题生成请求 DTO
export interface QuestionGenerationRequestDTO {
  courseName: string;
  knowledgePoints: string[];
  questionTypes: ('SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'FILL_IN_THE_BLANK' | 'SHORT_ANSWER')[];
  countPerType: number;
  personalDocumentIds?: number[]; // 【新增】可选，基于上传的课件出题
  sessionId?: string;             // 【新增】可选，用于多轮试题生成会话
}

// 试题生成响应 DTO
export interface QuestionGenerationResponseDTO {
    generatedQuestions: { // 【修改】字段名从 questions 改为 generatedQuestions
        type: 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'FILL_IN_THE_BLANK' | 'SHORT_ANSWER' | string; // 题型
        stem: string;       // 题干
        options?: string[]; // 选项 (选择题)
        answer: string;     // 答案
    }[];
    sessionId: string; // 【新增】返回会话ID
}

// 教学大纲生成请求 DTO
export interface SyllabusGenerationRequestDTO {
    courseName: string;
    courseHours: number;
    targetAudience: string;
    keyTopics: string[];
    sessionId?: string; // 【新增】可选，用于多轮大纲生成会话
}

// 教学大纲生成响应 DTO (与文档一致，更详细)
export interface SyllabusGenerationResponseDTO {
    courseName: string;
    courseDescription?: string;
    totalHours?: number;
    weeklySchedule?: {
      weekNumber: number;
      topicTitle: string;
      learningObjectives: string[];
      assignments: string;
    }[];
    sessionId: string; // 【新增】返回会话ID
}


// --- 模块 6 & 7: RAG & Chat (RAG问答与聊天会话管理) ---

// 统一的会话消息DTO (后端会话消息的标准结构)
export interface ChatMessageDTO {
  type: 'user' | 'ai'; // 'user' 表示用户消息, 'ai' 表示AI消息
  content: string;    // 消息内容 (文本或Markdown)
  createdAt: string;  // 消息创建时间 (ISO 8601 格式)
  imageUrl?: string;  // 可选，用于拍照搜题等
}

// 会话概要DTO (会话列表项)
export interface ChatSessionSummaryDTO {
    sessionId: string;
    title: string;
    lastMessageTime: string; // 最新消息的时间
    updatedAt: string; // 用于排序的会话更新时间
    backendApiType: 'RAG_QUERY' | 'PHOTO_QNA' | 'RESUME_ANALYSIS' | 'QUESTION_GENERATION' | 'SYLLABUS_GENERATION'; // 会话类型
}

// 会话详情DTO (包含所有消息历史)
export interface ChatSessionDetailDTO {
    sessionId: string;
    title: string;
    messages: ChatMessageDTO[]; // 详细消息列表
    createdAt: string; // 会话创建时间
    updatedAt: string; // 会话最后更新时间
    backendApiType: 'RAG_QUERY' | 'PHOTO_QNA' | 'RESUME_ANALYSIS' | 'QUESTION_GENERATION' | 'SYLLABUS_GENERATION';
}

export interface SourceDTO {
  documentId: number;
  sourceName: string; // 文件名
  topic: string;      // 主题
  content: string;    // 检索到的原文片段
}

// --- 模块 9: Admin Panel (管理员后台) ---

// 用户列表项 (仅显示基本信息)
export interface UserListItemDTO {
    userId: string;
    username: string;
    email: string;
    roleName: string;
    status: 'ENABLED' | 'DISABLED' | 'PENDING_VERIFICATION';
    createdAt: string;
}

// 管理员更新用户角色请求体
export interface UpdateUserRoleRequestDTO {
    newRoleId: number;
}

// 管理员更新用户状态请求体
export interface UpdateUserStatusRequestDTO {
    newStatus: 'ENABLED' | 'DISABLED' | 'PENDING_VERIFICATION';
}

// 管理员获取用户详情响应 (Admin Panel API 文档中的结构)
export interface AdminUserDetailDTO {
  basicInfo: {
    userId: string;
    username: string;
    email: string;
    roleName: string;
    status: 'ENABLED' | 'DISABLED' | 'PENDING_VERIFICATION';
    createdAt: string;
  };
  profileInfo: UserProfileDTO;
  apiKeys: ApiKeyConfigResponse[];
}

// 【新增】管理员仪表盘统计数据 DTO
// export interface DashboardStatsResponse {
//     systemStatus: {
//         totalUsers: number;
//         usersByRole: { [key: string]: number; }; // 键是角色名，值是数量
//         totalPublicDocuments: number;
//         totalPersonalDocuments: number;
//         documentsByTopic: { [key: string]: number; }; // 键是主题名，值是数量
//         totalMemory: number; // MB
//         freeMemory: number;  // MB
//         cpuUsage: number;    // 百分比，如 75.48
//     };
//     apiCallsByFunction: { [key: string]: number; }; // 键是功能名，值是调用次数 (柱状图)
//     dailyApiCalls: {
//         labels: string[]; // 日期标签
//         data: number[];   // 每日调用次数
//     };
// }


// --- 通用分页响应结构 (Spring Page) ---
// 对应 Spring Data JPA 的 Page 对象
export interface Page<T> {
  content: T[];         // 当前页的数据列表
  totalPages: number;   // 总页数
  totalElements: number;// 总元素数量
  size: number;         // 每页大小
  number: number;       // 当前页码 (0-based)
  // 更多 Spring Page 字段，如果需要可以补充：
  // first: boolean;
  // last: boolean;
  // numberOfElements: number;
}