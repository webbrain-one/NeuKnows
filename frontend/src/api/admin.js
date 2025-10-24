import request from './index';

/**
 * [真实API] 分页获取用户列表
 * @param {object} params - 查询参数，例如 { page, size, sort, username, roleName }
 * @returns {Promise<object>}
 */
export const getUsersApi = (params) => {
    return request({
        url: '/admin/users',
        method: 'get',
        params,
        timeout: 30000,
    });
};

/**
 * [真实API] 修改用户角色
 * @param {string} userId
 * @param {object} data - { newRoleId }
 * @returns {Promise<void>}
 */
export const updateUserRoleApi = (userId, data) => {
    return request({
        url: `/admin/users/${userId}/role`,
        method: 'put',
        data,
    });
};

/**
 * [真实API] 修改用户账户状态(启用/禁用)
 * @param {string} userId
 * @param {object} data - { newStatus }
 * @returns {Promise<void>}
 */
export const updateUserStatusApi = (userId, data) => {
    return request({
        url: `/admin/users/${userId}/status`,
        method: 'put',
        data,
    });
};

/**
 * 上传身份认证名单 (CSV)
 * @param {File} file
 */
export const uploadVerificationDataApi = (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return request({
        url: '/admin/verification-data/upload',
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 60000,
    });
};

/**
 * 上传公共知识库文档
 * @param {object} params - 包含文件和元数据的对象
 * @param {File} params.file - 要上传的文件
 * @param {string} params.sourceName - 来源名称
 * @param {string} params.topic - 主题
 * @param {string} params.sourceType - 来源类型，例如 'OFFICIAL' 或 'UNOFFICIAL'
 */
export const uploadPublicDocumentApi = ({ file, sourceName, topic, sourceType }) => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('sourceName', sourceName);
    formData.append('topic', topic);
    // 从参数中获取 sourceType，不再硬编码
    formData.append('sourceType', sourceType); 
    return request({
        url: '/admin/knowledge-base/upload',
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 120000,
    });
};
/**
 * 获取公共知识库文档列表
 * @param {object} params
 */
export const getPublicDocumentsApi = (params) => {
    return request({
        url: '/admin/knowledge-base/documents',
        method: 'get',
        params,
    });
};

/**
 * 删除公共知识库文档
 * @param {number} docId
 */
export const deletePublicDocumentApi = (docId) => {
    return request({
        url: `/admin/knowledge-base/documents/${docId}`,
        method: 'delete',
    });
};

/**
 * [真实API] 获取指定用户的详细信息
 * @param {string} userId - 要查询的用户的ID
 * @returns {Promise<any>}
 */
export const getUserByIdApi = (userId) => {
    return request({
        url: `/admin/users/${userId}`,
        method: 'get',
    });
};

// ==================== 新增的 Dashboard API ====================
/**
 * [新真实API] 获取仪表盘所有统计数据
 * @returns {Promise<object>} 返回包含 systemStatus, apiCallsByFunction, dailyApiCalls 的聚合数据对象
 */
export const getDashboardStatsApi = () => {
    return request({
        url: '/admin/system/dashboard-stats', // 使用新的统一接口
        method: 'get',
        timeout: 30000, // 设置一个合理的超时时间
    });
};
// ==========================================================