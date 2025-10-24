// 文件: src/utils/assetUrlProcessor.js

import request from '@/api/index'; // 引入axios实例，用于获取baseURL

// 从 Axios 实例的 baseURL 中提取出 Origin，例如 http://localhost:8080/api/v1 => http://localhost:8080
// 这个是前端应用的baseURL，不适用于静态资源
const frontendBaseOrigin = new URL(request.defaults.baseURL).origin;

// === 定义后端静态资源的Base URL ===
// ！！请确保这个URL是后端图片服务的实际可访问地址，例如：http://172.18.37.208:8080
// ！！这是关键，必须与后端图片服务的实际监听地址和端口一致
const BACKEND_ASSET_BASE_URL = 'http://172.18.37.208:8080'; 
// ===========================================

/**
 * 辅助函数：将后端返回的头像/静态资源URL处理为可直接用于前端<img>标签的URL
 * 这个函数现在只负责将后端给的【原始】URL（无论是相对路径还是带localhost的完整URL）
 * 转换为【前端浏览器可直接访问】的完整URL。
 * @param {string | null | undefined} backendOriginalUrl 后端返回的原始头像URL字符串（例如 "/avatars/xxx.png" 或 "http://localhost:8080/avatars/xxx.png"）
 * @returns {string | null} 处理后的、浏览器可直接访问的完整URL
 */
export const processBackendAssetUrlForDisplay = (backendOriginalUrl) => {
  if (!backendOriginalUrl) return null;

  // 1. 如果后端返回的是完整的URL（包括 http://localhost:8080 或 http://172.18.37.208:8080）
  if (backendOriginalUrl.startsWith('http://') || backendOriginalUrl.startsWith('https://')) {
    // 确保将其中可能的 'localhost' 替换为实际的 IP，然后直接返回
    return backendOriginalUrl.replace('localhost', '172.18.37.208'); 
  }
  
  // 2. 如果后端返回的是相对路径（例如 "/avatars/xxx.png"）
  // 则与后端静态资源的 Base URL 拼接
  // 注意：这里用 BACKEND_ASSET_BASE_URL 而不是 frontendBaseOrigin
  return `${BACKEND_ASSET_BASE_URL}${backendOriginalUrl.startsWith('/') ? backendOriginalUrl : '/' + backendOriginalUrl}`;
};