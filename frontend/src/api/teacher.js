import request from './index';
// 删除了对类型定义的导入，因为在JS文件中不需要
// import type { 
//     QuestionGenerationRequestDTO, 
//     QuestionGenerationResponseDTO,
//     SyllabusGenerationRequestDTO,
//     SyllabusGenerationResponseDTO
// } from '@/types/api';

/**
 * 智能生成试题
 * @param {object} data - 试题生成请求数据，包含 courseName, knowledgePoints, questionTypes, countPerType, personalDocumentIds?, sessionId?
 * @returns {Promise<object>} - 试题生成响应数据，包含 generatedQuestions 和 sessionId
 */
export const generateQuestionsApi = (data) => { // <--- 移除类型注释
    return request({
        url: '/teacher/generate-questions',
        method: 'post',
        data,
        timeout: 120000, // 耗时操作，设置长超时
    });
};

/**
 * 智能生成教学大纲
 * @param {object} data - 教学大纲生成请求数据，包含 courseName, courseHours, targetAudience, keyTopics, sessionId?
 * @returns {Promise<object>} - 教学大纲生成响应数据，包含 courseName, courseDescription?, totalHours?, weeklySchedule?, sessionId
 */
export const generateSyllabusApi = (data) => { // <--- 移除类型注释
    return request({
        url: '/teacher/generate-syllabus',
        method: 'post',
        data,
        timeout: 120000, // 耗时操作，设置长超时
    });
};