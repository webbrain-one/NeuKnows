import request from './index';

/**
 * 上传学生个人教务文件 (成绩单、培养方案等)
 * @param {File} file
 */
export const uploadAcademicRecordsApi = (file) => {
  const formData = new FormData();
  formData.append('file', file);
   formData.append('sourceType', 'UNOFFICIAL'); 
  return request({
    url: '/student/academic-records/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 120000,
  });
};

/**
 * 基于已上传的教务文件进行智能问答
 * @param {object} data - { question, sessionId }
 */
export const queryAcademicRecordsApi = (data) => {
  return request({
    url: '/student/academic-records/query',
    method: 'post',
    data,
     timeout: 120000,
  });
};

/**
 * 拍照搜题/问答
 * @param {File} image - 题目图片
 * @param {string} [question] - 附加问题
 * @param {string} [sessionId] - 会话ID
 */
export const photoQueryApi = ({ image, question, sessionId }) => {
    const formData = new FormData();
    formData.append('image', image);
    if(question) formData.append('question', question);
    if(sessionId) formData.append('sessionId', sessionId);

    return request({
        url: '/student/qna/ask',
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 120000,
    });
}



/**
 * 智能简历分析
 * @param {object} data - { resumeFile?, resumeText?, jobDescription }
 * @returns {Promise<import('@/types/api').ResumeAnalysisResponseDTO>}
 */
export const analyzeResumeApi = ({ resumeFile, resumeText, jobDescription }) => {
    const formData = new FormData();
    if(resumeFile) formData.append('resumeFile', resumeFile);
    if(resumeText) formData.append('resumeText', resumeText);
    formData.append('jobDescription', jobDescription);

    return request({
        url: '/student/resume/analyze',
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 120000,
    })
}

// ...

// ...

// ... 其他学生接口 ...



// ... uploadAcademicRecordsApi, queryAcademicRecordsApi, photoQueryApi, analyzeResumeApi ...
// (之前已提供，保持不变)

/**
 * 获取学生已上传的教务文件列表
 * @param {object} params - { page, size, sort }
 */
export const getAcademicRecordsApi = (params) => {
    return request({
        url: '/student/academic-records',
        method: 'get',
        params,
    });
};

/**
 * 删除指定的教务文件
 * @param {number} docId - 文档 ID
 */
export const deleteAcademicRecordApi = (docId) => {
    return request({
        url: `/student/academic-records/${docId}`,
        method: 'delete',
    });
};