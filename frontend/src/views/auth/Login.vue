<template>
  <div class="form-container">
    <el-card class="form-card">
      <template #header>
        <div class="card-header">
          <span>东大知道 - 用户登录</span>
        </div>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" @submit.native.prevent="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="loading" style="width: 100%;">登录</el-button>
        </el-form-item>
      </el-form>
      <div class="footer-actions">
        <el-button 
          @click="goToRegister" 
          type="primary" 
          style="width: 100%;" 
          size="large"
        >
          没有账号？立即注册
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { useUserStore } from '@/store/user';
import { ElMessage } from 'element-plus';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();
const formRef = ref(null);
const loading = ref(false);

const form = reactive({
  username: '',
  password: '',
});

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

const handleLogin = async () => {
  if (!formRef.value) return;
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      const success = await userStore.login(form);
      loading.value = false;

      if (success) {
        ElMessage.success('登录成功！');
        
        const redirectUrl = route.query.redirect;
        
        if (redirectUrl) {
          // 如果是被拦截后跳转过来的，则回到原先想去的页面
          router.push(redirectUrl);
        } else {
          // 否则，根据用户角色跳转到各自的专属首页
          const role = userStore.userRole;
          
          switch (role) {
            case '管理员':
              router.push('/admin/dashboard');
              break;
            case '学生':
              router.push('/student/academic-qa');
              break;
            case '教师':
              router.push('/teacher/assistant');
              break;
            case '游客': 
              router.push('/user/welcome'); // 跳转到游客专属欢迎页
              break;
            default:
              // 对于其他未知角色或 null，安全起见跳转到主页
              router.push('/');
              break;
          }
        }
      }
      // 如果 login() 返回 false，axios 拦截器已经弹出了错误消息，这里无需额外处理。
    }
  });
};

const goToRegister = () => {
  router.push('/auth/register');
};
</script>

<style scoped>
/* 样式与注册页相同 */
.form-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background-color: #f0f2f5;
}
.form-card {
  width: 400px;
}
.card-header {
  text-align: center;
  font-size: 20px;
}
.footer-link {
  text-align: center;
  margin-top: 10px;
}
</style>