<template>
  <div class="home-page">
    <!-- 顶部 Logo (保持不变) -->
    <div class="top-bar">
      <span class="logo-text">东大知道</span>
    </div>

    <!-- START: 主要内容区，改为左右布局 -->
    <div class="main-content">
      
      <!-- 左侧：游客问答系统 -->
      <el-card class="chat-panel" shadow="lg">
        <template #header>
          <div class="card-header">
            <span>访客咨询 (招生、公开信息)</span>
          </div>
        </template>
        <div class="chat-wrapper">
          <ChatWindow 
            :on-send="handleVisitorMessage"
            :initial-messages="visitorMessages"
            :is-loading="isQuerying"
            current-key="visitor_chat"
          />
        </div>
      </el-card>

      <!-- 右侧：欢迎与操作区 -->
      <div class="hero-panel">
        <h1 class="title">欢迎来到“东大知道”</h1>
        <p class="subtitle">一个集信息查询、学业辅助、职业规划于一体的综合服务平台。</p>
        <div class="action-buttons">
          <el-button type="primary" size="large" @click="goToLogin" round>用户登录</el-button>
          <el-button size="large" @click="goToRegister" round>立即注册</el-button>
        </div>
      </div>

    </div>
    <!-- END: 主要内容区结束 -->
  </div>
</template>

<script setup>
// <script setup> 部分的代码与上一版相同，无需改动
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import ChatWindow from '@/components/chat/ChatWindow.vue';
import { publicQueryApi } from '@/api/common';

const router = useRouter();
const goToLogin = () => router.push('/auth/login');
const goToRegister = () => router.push('/auth/register');

const visitorMessages = ref([]);
const isQuerying = ref(false);

const handleVisitorMessage = async (question) => {
  if (isQuerying.value) return;
  isQuerying.value = true;
  visitorMessages.value.push({ role: 'user', content: question });
  try {
    const response = await publicQueryApi({ question });
    visitorMessages.value.push({ role: 'assistant', content: response.answer });
  } catch (error) {
    visitorMessages.value.push({ role: 'assistant', content: '抱歉，当前服务繁忙，请稍后再试。' });
  } finally {
    isQuerying.value = false;
  }
};
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: #f5f7fa;
  overflow: hidden; /* 防止页面出现不必要的滚动条 */
}

.top-bar {
  padding: 15px 40px;
  flex-shrink: 0;
  width: 100%;
  box-sizing: border-box;
}

.logo-text {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
}

/* 核心布局：左右结构 */
.main-content {
  flex-grow: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 40px; /* 左右两栏的间距 */
  padding: 0 40px 40px 40px;
  overflow: hidden;
}

/* 左侧聊天面板 */
.chat-panel {
  width: 40%; /* 占据大部分宽度 */
  height: 80vh; /* 设置一个固定的、相对屏幕的高度 */
  max-height: 800px;
  min-width: 500px;
  display: flex;
  flex-direction: column;
  border-radius: 12px;
}

.chat-panel :deep(.el-card__header) {
  font-weight: 500;
  color: #303133;
  border-bottom: 1px solid #e4e7ed;
}

.chat-panel :deep(.el-card__body) {
  flex-grow: 1;
  padding: 0;
  /* 关键：让内部的 chat-wrapper 能正确撑满 */
  height: 0; 
}

.chat-wrapper {
  width: 100%;
  height: 100%;
}

/* 右侧欢迎与操作面板 */
.hero-panel {
  width: 35%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  text-align: left; /* 文字左对齐，更显专业 */
  padding-left: 20px;
}

.title {
  font-size: 3rem;
  font-weight: 700;
  color: #2c3e50;
  margin-bottom: 1rem;
}

.subtitle {
  font-size: 1.1rem;
  color: #606266;
  line-height: 1.7;
}

.action-buttons {
  margin-top: 30px;
  display: flex;
  gap: 15px;
}
</style>