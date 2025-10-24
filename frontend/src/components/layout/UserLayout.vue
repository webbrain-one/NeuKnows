<!-- src/components/layout/UserLayout.vue -->
<template>
  <el-container class="layout-container">
    <!-- 侧边栏 (保持不变) -->
    <el-aside width="200px" class="layout-aside">
      <div class="logo">东大知道</div>
      <el-menu :default-active="activeMenu" class="el-menu-vertical" router>
        <!-- ... 菜单项代码保持不变 ... -->
        <template v-if="userStore.userRole === '学生'">
          <el-menu-item index="/student/academic-qa"><el-icon><QuestionFilled /></el-icon><span>专属教务问答</span></el-menu-item>
          <el-menu-item index="/student/photo-search"><el-icon><CameraFilled /></el-icon><span>拍照搜题</span></el-menu-item>
          <el-menu-item index="/student/resume"><el-icon><Document /></el-icon><span>简历分析</span></el-menu-item>
        </template>
        <template v-else-if="userStore.userRole === '教师'">
          <el-menu-item index="/teacher/assistant"><el-icon><DataAnalysis /></el-icon><span>教学辅助工具</span></el-menu-item>
        </template>
        <template v-if="userStore.userRole === '游客'">
          <el-menu-item index="/user/welcome">
            <el-icon><HomeFilled /></el-icon>
            <span>游客中心</span>
          </el-menu-item>
        </template>
        <el-menu-item v-if="userStore.userRole === '游客'" index="/user/certification">
          <el-icon><UserFilled /></el-icon>
          <span>身份认证</span>
        </el-menu-item>
        <el-menu-item index="/user/knowledge"><el-icon><Files /></el-icon><span>个人知识库</span></el-menu-item>
      </el-menu>
    </el-aside>
    
    <el-container>
      <!-- 顶部 Header -->
      <el-header class="layout-header">
        <div class="breadcrumb">
          <span>{{ route.meta.title || '当前页面' }}</span>
        </div>
        <div class="user-info">
          <span>欢迎, {{ userStore.userInfo?.username }} ({{ userStore.userRole }})</span>
          <el-dropdown>
            <span class="el-dropdown-link">
              
              <!-- ==================== 核心修改区域 START ==================== -->
              <!-- 使用 :src 属性来显示图片头像 -->
              <!-- 如果 processedAvatarUrl 为空，el-avatar 会自动显示其插槽内的内容 (文字头像) -->
              <el-avatar 
                size="small" 
                :src="processedAvatarUrl"
                :style="{ backgroundColor: avatarBgColor }" 
                style="margin-right: 8px;"
              >
                {{ avatarText }}
              </el-avatar>
              <!-- ==================== 核心修改区域 END ==================== -->

              个人中心
              <el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="goTo('/user/profile')">个人设置</el-dropdown-item>
                <el-dropdown-item @click="goTo('/user/certification')">身份认证</el-dropdown-item>
                <el-dropdown-item divided @click="userStore.logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      
      <!-- 内容主体 (保持不变) -->
      <el-main class="layout-main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useUserStore } from '@/store/user';
// 1. 导入您的 URL 处理工具函数
import { processBackendAssetUrlForDisplay } from '@/utils/assetUrlProcessor'; 
import { 
  ArrowDown, QuestionFilled, CameraFilled, Document, DataAnalysis,
  Files, UserFilled, HomeFilled,
} from '@element-plus/icons-vue';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();

const activeMenu = computed(() => route.path);

const goTo = (path) => {
  router.push(path);
};

// ==================== 核心修改区域 START ====================

// 2. 取消注释并保留这些计算属性，作为图片头像不存在时的后备方案
const avatarText = computed(() => {
  switch (userStore.userRole) {
    case '学生': return '学';
    case '教师': return '教';
    case '管理员': return '管';
    case '游客': return '游';
    default: return 'U';
  }
});

const avatarBgColor = computed(() => {
  switch (userStore.userRole) {
    case '学生': return '#409EFF';
    case '教师': return '#67C23A';
    case '管理员': return '#E6A23C';
    case '游客': return '#909399';
    default: return '#304156';
  }
});

// 3. 新增一个计算属性，用于处理并返回最终要在 <el-avatar> 上显示的 URL
const processedAvatarUrl = computed(() => {
  // 检查 store 中是否有 userInfo 和 avatarUrl
  if (userStore.userInfo && userStore.userInfo.avatarUrl) {
    // 使用您的工具函数来处理后端返回的 URL
    return processBackendAssetUrlForDisplay(userStore.userInfo.avatarUrl);
  }
  // 如果没有头像 URL，返回一个空字符串。
  // 这样 <el-avatar> 就会自动使用插槽中的文字头像作为后备。
  return ''; 
});

// ==================== 核心修改区域 END ====================
</script>

<style scoped>
/* 样式部分保持不变 */
.layout-container { height: 100vh; }
.layout-aside { background-color: #304156; color: #fff; }
.logo { height: 60px; line-height: 60px; text-align: center; font-size: 20px; font-weight: bold; color: #fff; }
.el-menu-vertical { border-right: none; background-color: #304156; }
.el-menu-vertical .el-menu-item { color: #bfcbd9; }
.el-menu-vertical .el-menu-item:hover, .el-menu-vertical .el-menu-item.is-active { background-color: #263445; color: #409EFF; }
.el-menu-vertical .el-icon { margin-right: 5px; }

.layout-header { display: flex; justify-content: space-between; align-items: center; background-color: #fff; border-bottom: 1px solid #dcdfe6; }
.user-info { display: flex; align-items: center; }
.user-info .el-dropdown-link { cursor: pointer; display: flex; align-items: center; }

.layout-main { background-color: #f0f2f5; padding: 20px; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s ease; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>