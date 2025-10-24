import request from './index';

/**
 * 用户注册
 * @param {object} data - { username, email, password }
 */
export const registerApi = (data) => {
  return request({
    url: '/auth/register',
    method: 'post',
    data,
  });
};

/**
 * 用户登录
 * @param {object} data - { username, password }
 */
export const loginApi = (data) => {
  return request({
    url: '/auth/login',
    method: 'post',
    data,
  });
};