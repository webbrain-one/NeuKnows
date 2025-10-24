// src/api/index.js (增强版)
import axios from 'axios';
import { useUserStore } from '@/store/user';
import { ElMessage } from 'element-plus';

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10000, 
});

// 请求拦截器 (保持不变)
service.interceptors.request.use(
  (config) => {
    const userStore = useUserStore();
    if (userStore.token) {
      config.headers['Authorization'] = `Bearer ${userStore.token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 响应拦截器 (重写错误处理部分)
service.interceptors.response.use(
  /**
   * HTTP 状态码为 2xx 时进入这里
   */
  (response) => {
    // 处理文件/Blob响应
    if (response.config.responseType === 'blob') {
      return response.data;
    }

    // 处理标准 JSON 响应
    const res = response.data;
    
    // 根据业务码 success 判断
    if (res && res.success) {
      return res.data;
    } else {
      ElMessage.error(res?.message || '操作失败，响应格式不正确');
      return Promise.reject(new Error(res?.message || 'Business Error'));
    }
  },
  /**
   * HTTP 状态码为非 2xx 时进入这里
   */
  (error) => {
    console.error('--- Axios HTTP Error Interceptor ---');
    console.dir(error);

    let errorMessage = '服务器发生未知错误';

    if (error.response) {
      // 服务器有响应，但状态码是 3xx, 4xx, 5xx
      const { status, data } = error.response;
      
      // ==================== START: 核心修改 ====================
      // 优先使用后端返回的详细错误信息
      const backendMessage = data?.message || '';

      // 1. 根据后端返回的 message 内容判断特定业务错误
      if (backendMessage.includes('锁定') || backendMessage.includes('禁用')) {
        errorMessage = '该用户帐号已被锁定或禁用';
      } 
      // 2. 如果不是特定业务错误，再根据 HTTP 状态码判断通用网络错误
      else if (status === 401) {
        errorMessage = '认证失败或Token已过期，请重新登录';
        // 使用动态导入确保 useUserStore 可用
        const userStore = useUserStore();
        userStore.logout();
      } else if (status === 403) {
        errorMessage = '您没有权限执行此操作';
      } else if (status === 404) {
        errorMessage = '请求的资源未找到';
      } else {
        // 3. 如果以上都不是，则使用后端 message 或通用状态码提示
        errorMessage = backendMessage || `服务器错误，状态码: ${status}`;
      }
      // ==================== END: 核心修改 ====================

    } else if (error.code === 'ECONNABORTED' || error.message.includes('timeout')) {
      errorMessage = '请求超时，请检查您的网络或稍后重试';
    } else if (error.request) {
      errorMessage = '网络错误，无法连接到服务器';
    }
    
    ElMessage.error(errorMessage);
    return Promise.reject(error);
  }
);

export default service;