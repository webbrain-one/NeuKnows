import request from './index';

/**
 * 获取当前登录用户的个人资料
 * @returns {Promise<import('@/types/api').UserProfileDTO>}
 */
export const getProfileApi = () => {
  return request({
    url: '/user/profile',
    method: 'get',
  });
};



/**
 * [新API] 更新个人资料 (用户名/头像)
 * @param {{ username?: string; avatarUrl?: string }} data
 * @returns {Promise<{ userProfile: import('@/types/api').UserProfileDTO; accessToken?: string }>}
 */
export const updateProfileApi = (data) => {
  return request({
    url: '/user/profile',
    method: 'put',
    data,
  });
};

/**
 * [新API] 修改密码
 * @param {{ currentPassword, newPassword, confirmPassword }} data
 * @returns {Promise<void>}
 */
export const changePasswordApi = (data) => {
  return request({
    url: '/user/password/change',
    method: 'post',
    data,
  });
};
/**
 * 提交身份认证信息
 * @param {object} data - { identityType, identityNumber, realName }
 */
export const submitCertificationApi = (data) => {
  return request({
    url: '/user/certification',
    method: 'post',
    data,
  });
};


/**
 * [新API] 上传头像文件
 * @param {File} avatarFile
 * @returns {Promise<{ avatarUrl: string }>}
 */
export const uploadAvatarApi = (avatarFile) => {
  const formData = new FormData();
  formData.append('avatar', avatarFile); // 对应后端接口的 key: 'avatar'
  return request({
    url: '/files/upload/avatar', // 对应模块二的 Endpoint
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }, // 确保设置正确的内容类型
  });
};


/**
 * 获取用户自己的 API Key 配置列表
 */
export const getApiKeysApi = () => {
  return request({
    url: '/user/api-keys',
    method: 'get',
  });
};

/**
 * 保存或更新一个 API Key 配置
 * @param {object} data - { providerName, apiKey, isEnabled }
 */
export const saveApiKeyApi = (data) => {
  return request({
    url: '/user/api-keys',
    method: 'post',
    data,
  });
};

/**
 * [真实API] 更新用户的模型偏好设置
 * @param {object} data - { providerName, modelName }
 * @returns {Promise<any>} // 返回值是更新后的 UserProfileDTO
 */
export const updateUserPreferenceApi = (data) => {
    return request({
        // 按照 API 文档，接口是 /user/profile/model-preference
        url: '/user/profile/model-preference',
        method: 'post',
        data, // 请求体是 { providerName, modelName }
    });
};
