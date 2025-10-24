import request from './index';

/**
 * 上传个人文档
 * @param {File} file - 要上传的文件
 * @returns {Promise<import('@/types/api').PersonalDocumentMetadataDTO>}
 */
// /src/api/common.js

export const uploadPersonalDocumentApi = (file) => {
  const formData = new FormData();
  formData.append('file', file);

  // 不再将 sourceType 添加到 formData 中

  return request({
    // 将 sourceType 作为 URL 查询参数
    url: '/personal-kb/upload?sourceType=UNOFFICIAL',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000,
  });
};

/**
 * 获取个人文档列表 (分页)
 * @param {{ page: number, size: number, sort: string }} params - 分页和排序参数
 * @returns {Promise<import('@/types/api').Page<import('@/types/api').PersonalDocumentMetadataDTO>>}
 */
export const getPersonalDocumentsApi = (params) => {
  return request({
    url: '/personal-kb/documents',
    method: 'get',
    params,
  });
};

/**
 * 删除指定的个人文档
 * @param {number} docId - 文档 ID
 * @returns {Promise<void>}
 */
export const deletePersonalDocumentApi = (docId) => {
  return request({
    url: `/personal-kb/documents/${docId}`,
    method: 'delete',
  });
};


/**
 * 公开信息问答 (游客/教师使用)
 * @param {import('@/types/api').RagQueryRequest} data
 * @returns {Promise<import('@/types/api').RagQueryResponse>}
 */
export const publicQueryApi = (data) => {
    return request({
        url: '/rag/public-query',
        method: 'post',
        data,
        timeout: 100000,
    });
};

/**
 * 登录用户的综合问答 (学生/管理员使用)
 * @param {import('@/types/api').RagQueryRequest} data
 * @returns {Promise<import('@/types/api').RagQueryResponse>}
 */
export const comprehensiveQueryApi = (data) => {
    return request({
        url: '/rag/query',
        method: 'post',
        data,
        timeout: 60000,
    });
};

/**
 * 获取我的会话列表
 * @returns {Promise<import('@/types/api').ChatSessionSummaryDTO[]>}
 */
export const getMySessionsApi = () => {
    return request({
        url: '/sessions',
        method: 'get',
    });
};

/**
 * 获取指定会话的详情（含历史记录）
 * @param {string} sessionId
 * @returns {Promise<any>} // 返回值复杂，暂时用 any
 */
export const getSessionDetailApi = (sessionId) => {
    return request({
        url: `/sessions/${sessionId}`,
        method: 'get',
    });
};

/**
 * 删除指定会话
 * @param {string} sessionId
 * @returns {Promise<void>}
 */
export const deleteSessionApi = (sessionId) => {
    return request({
        url: `/sessions/${sessionId}`,
        method: 'delete',
    });
};


// --- START OF FILE src/api/common.js ---

// ... (文件前面的内容保持不变)

/**
 * [新真实API] 更新会话标题
 * @param {string} sessionId - 要更新的会话ID
 * @param {object} data - { newTitle }
 * @returns {Promise<void>}
 */
export const updateSessionTitleApi = (sessionId, data) => {
    return request({
        url: `/sessions/${sessionId}/title`,
        method: 'put',
        data,
    });
};