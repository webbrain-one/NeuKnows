<!-- 文件: src/components/chat/AuthenticatedImage.vue -->
<template>
  <!-- 如果图片加载成功，显示图片 -->
  <img v-if="imageSrc" :src="imageSrc" alt="用户上传的图片" class="user-uploaded-image" />
  
  <!-- 如果正在加载，显示一个加载指示器 -->
  <div v-else-if="isLoading" class="loading-placeholder">
    <el-icon class="is-loading"><Loading /></el-icon>
    <span>图片加载中...</span>
  </div>

  <!-- 如果加载失败，显示错误提示 -->
  <div v-else class="error-placeholder">
    <el-icon><PictureRounded /></el-icon>
    <span>图片加载失败</span>
  </div>
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted } from 'vue';
import request from '@/api/index'; // <--- 关键：确保这里导入的是带拦截器的 axios 实例
import { useUserStore } from '@/store/user';
import { Loading, PictureRounded } from '@element-plus/icons-vue';

const props = defineProps({
  src: { // 这是后端返回的原始图片URL (如 http://172.18.37.208:8080/avatars/...)
    type: String,
    required: true,
  },
});

const imageSrc = ref(''); // 实际用于 <img :src=""> 的 Blob URL
const isLoading = ref(false);
const userStore = useUserStore();

// 存储临时的blob URL，以便组件卸载时可以释放
let blobUrl = null;

const fetchImage = async (url) => {
  // 如果没有 URL 或者用户未登录 (没有 Token)，则不尝试加载图片
  if (!url || !userStore.token) {
    imageSrc.value = ''; // 清空图片
    return;
  }
  
  // 如果之前有 blob URL，先释放它以避免内存泄漏
  if (blobUrl) {
    URL.revokeObjectURL(blobUrl);
    blobUrl = null;
  }

  isLoading.value = true;
  imageSrc.value = ''; // 清空旧的图片URL，显示加载状态

  try {
    const response = await request.get(url, {
      responseType: 'blob', // <--- 关键：设置响应类型为 Blob
      // Headers 会在 request 拦截器中自动添加 Authorization 头
    });
    
    // ==================== 核心修改在这里 ====================
    // 因为拦截器已经返回了 response.data，所以这里的 'response' 变量就是 Blob 对象本身
    blobUrl = URL.createObjectURL(response); 
    // ==================== 修改结束 ====================

    imageSrc.value = blobUrl;

  } catch (error) {
    console.error('加载认证图片失败:', error);
    imageSrc.value = ''; // 加载失败时清空
  } finally {
    isLoading.value = false;
  }
};

// 组件挂载时，获取图片
onMounted(() => {
  fetchImage(props.src);
});

// 当图片的 URL (props.src) 发生变化时，重新获取
watch(() => props.src, (newUrl) => {
  fetchImage(newUrl);
});

// 组件卸载时，释放创建的 blob URL，防止内存泄漏
onUnmounted(() => {
  if (blobUrl) {
    URL.revokeObjectURL(blobUrl);
  }
});
</script>

<style scoped>
.user-uploaded-image {
  max-width: 100%;
  height: auto;
  /* 如果是作为头像，还需要额外的样式来控制大小和圆形 */
  /* 例如：width: 24px; height: 24px; border-radius: 50%; object-fit: cover; */
  display: block; /* 防止图片底部有额外空白 */
}
.loading-placeholder, .error-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  /* 需要设置具体的宽度和高度，否则可能不显示或布局混乱 */
  width: 100%; /* 或者固定值，如 24px */
  height: 100%; /* 或者固定值，如 24px */
  background-color: #f5f7fa;
  border-radius: 8px;
  color: #909399;
  min-height: 100px; /* 临时示例，实际应根据头像大小调整 */
}
.loading-placeholder .el-icon, .error-placeholder .el-icon {
  font-size: 24px;
  margin-bottom: 8px;
}
</style>