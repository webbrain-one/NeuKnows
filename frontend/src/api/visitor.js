import request from './index';

/**
 * 招生智能咨询
 * @param {import('@/types/api').RagQueryRequest} data
 * @returns {Promise<import('@/types/api').RagQueryResponse>}
 */
export const admissionsQueryApi = (data) => {
    return request({
        url: '/visitor/admissions-query',
        method: 'post',
        data,
         timeout: 120000,
    });
};