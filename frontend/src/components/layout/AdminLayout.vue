<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside width="200px" class="layout-aside">
      <div class="logo">后台管理</div>
      <el-menu :default-active="activeMenu" class="el-menu-vertical" router>
        <el-menu-item index="/admin/dashboard">
          <el-icon><Monitor /></el-icon>
          <span>系统监控</span>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/content">
          <el-icon><Management /></el-icon>
          <span>内容管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/knowledge">
          <el-icon><Files /></el-icon> 
          <span>个人知识库</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    
    <!-- 右侧主内容区 -->
    <el-container>
      <!-- 顶部 Header -->
      <el-header class="layout-header">
        <div class="breadcrumb">
           <span>{{ route.meta.title || '当前页面' }}</span>
        </div>
        
        <!-- START: 右上角用户信息区已替换为下拉菜单 -->
        <div class="user-info">
          <span>欢迎, {{ userStore.userInfo?.username }} (管理员)</span>
          <el-dropdown>
            <span class="el-dropdown-link">
              <el-avatar 
                size="small" 
                :style="{ backgroundColor: '#E6A23C', color: '#fff' }" 
                style="margin-right: 8px;"
              >
                管
              </el-avatar>
              个人中心
              <el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="goTo('/user/profile')">个人设置 (模型偏好)</el-dropdown-item>
                <el-dropdown-item divided @click="userStore.logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        <!-- END: 修改结束 -->

      </el-header>
      
      <!-- 内容主体 Main，包含 router-view -->
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router'; // 引入 useRouter
import { useUserStore } from '@/store/user';
import { Monitor, User, Management, Files, ArrowDown } from '@element-plus/icons-vue'; // 引入 ArrowDown

const route = useRoute();
const userStore = useUserStore();
const router = useRouter(); // 实例化 router

const activeMenu = computed(() => route.path);

// 新增跳转函数
const goTo = (path: string) => {
  router.push(path);
};
</script>

<style scoped>
.layout-container { height: 100vh; }
.layout-aside { background-color: #304156; }
.logo { height: 60px; line-height: 60px; text-align: center; font-size: 20px; font-weight: bold; color: #fff; }
.el-menu-vertical { border-right: none; background-color: #304156; }
.el-menu-vertical .el-menu-item { color: #bfcbd9; }
.el-menu-vertical .el-menu-item:hover, .el-menu-vertical .el-menu-item.is-active { background-color: #263445; color: #409EFF; }
.el-menu-vertical .el-icon {
  vertical-align: middle;
  margin-right: 5px;
  width: 24px;
  text-align: center;
}
.layout-header { display: flex; justify-content: space-between; align-items: center; background-color: #fff; border-bottom: 1px solid #dcdfe6; }
.user-info { display: flex; align-items: center; gap: 15px; }

/* 新增下拉菜单链接样式 */
.el-dropdown-link {
  cursor: pointer;
  display: flex;
  align-items: center;
  color: var(--el-color-primary);
}
.el-dropdown-link:focus {
  outline: none;
}

.layout-main { background-color: #f0f2f5; padding: 20px; }
</style>