import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
// --- 这是需要修改的地方 ---
import { loginApi } from '@/api/auth'; // 从 auth.js 导入 loginApi
import { getProfileApi } from '@/api/user'; // 从 user.js 导入 getProfileApi
// --- 修改结束 ---
import router from '@/router';
export const useUserStore = defineStore(
  'user',
  () => {
    const token = ref(null);
    const userInfo = ref(null);

    // 新增一个 action 用于直接设置 token
    function setToken(newToken) {
      token.value = newToken;
    }

    //登录方法，异步函数，内部用await等待返回值
    async function login(credentials) {
      try {
        const data = await loginApi(credentials);
        token.value = data.accessToken;
        // 登录成功后立即获取用户信息
        await fetchUserInfo();
        return true;
      } catch (error) {
        console.error('Login failed:', error);
        return false;
      }
    }
    // 获取用户信息
    async function fetchUserInfo() {
      if (!token.value) return;
      try {
        const data = await getProfileApi();
        userInfo.value = data;
      } catch (error) {
        console.error('Failed to fetch user info:', error);
        // 如果获取用户信息失败（可能是token失效），则登出
        logout();
      }
    }

    // 登出方法
    function logout() {
      token.value = null;
      userInfo.value = null;
      // 可选：清除其他持久化数据
      router.push('/auth/login');
    }

    // 计算属性，判断是否登录，自动监听token变化，有缓存机制，减少了计算次数，提高性能
    const isLoggedIn = computed(() => !!token.value);
    
    // 计算属性，获取用户角色
    const userRole = computed(() => userInfo.value?.role || null);


    //公开了哪些属性，方法是所有文件都可用的
    return {
      token,
      userInfo,
      isLoggedIn,
      userRole,
      login,
      fetchUserInfo,
      logout,
      setToken, // 暴露出去
    };
  },
  {
    // 开启持久化
    persist: {
      paths: ['token'], // 只持久化 token
    },
  }
);