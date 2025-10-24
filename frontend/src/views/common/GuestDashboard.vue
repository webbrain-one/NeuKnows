<template>
  <div class="guest-dashboard">
    <el-card class="welcome-card">
      <template #header>
        <div class="card-header">
          <span>欢迎您, {{ userStore.userInfo?.username }}!</span>
        </div>
      </template>

      <el-result
        icon="info"
        title="您的身份是“游客”"
        sub-title="为了解锁更多专属功能，请先完成身份认证"
      >
        <template #extra>
          <p class="description">
            认证为“学生”或“教师”后，您将可以访问：<br>
            专属教务问答、个人知识库、智能简历分析、教学辅助工具等强大功能。
          </p>
          <el-button type="primary" size="large" @click="goToCertification">
            立即前往身份认证
          </el-button>
        </template>
      </el-result>

      <el-divider>或者，您可以</el-divider>
      <div class="alternative-actions">
        <el-button text @click="goToHome">返回首页浏览公开信息</el-button>
        <el-button text type="danger" @click="userStore.logout">退出登录</el-button>
      </div>

    </el-card>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router';
import { useUserStore } from '@/store/user';

const router = useRouter();
const userStore = useUserStore();

const goToCertification = () => {
  router.push('/user/certification');
};

const goToHome = () => {
    router.push('/');
}
</script>

<style scoped>
.guest-dashboard {
  display: flex;
  justify-content: center;
  align-items: center;
  height: calc(100vh - 61px); /* 减去 Header 的高度 */
  background-color: #f0f2f5;
}
.welcome-card {
  width: 600px;
  text-align: center;
}
.card-header {
  font-size: 20px;
}
.description {
  color: #909399;
  line-height: 1.6;
  margin-bottom: 30px;
}
.alternative-actions {
  margin-top: 20px;
}
</style>