<template>
  <el-card>
    <template #header>身份认证</template>
    <div v-if="userStore.userInfo?.certificationStatus === 'VERIFIED'">
      <el-alert title="您已完成身份认证" type="success" :closable="false" show-icon>
        <p>姓名: {{ userStore.userInfo.realName }}</p>
        <p>身份: {{ userStore.userInfo.role }}</p>
        <p>学号/工号: {{ userStore.userInfo.studentId || userStore.userInfo.teacherId }}</p>
      </el-alert>
    </div>
    <el-form v-else :model="form" :rules="rules" ref="formRef" label-width="100px" @submit.native.prevent="handleSubmit">
      <el-form-item label="认证类型" prop="identityType">
        <el-radio-group v-model="form.identityType">
          <el-radio label="STUDENT">学生</el-radio>
          <el-radio label="TEACHER">教师</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="真实姓名" prop="realName">
        <el-input v-model="form.realName" placeholder="请输入您的真实姓名" />
      </el-form-item>
      <el-form-item label="学号/工号" prop="identityNumber">
        <el-input v-model="form.identityNumber" placeholder="请输入您的学号或工号" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" native-type="submit" :loading="loading">提交认证</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useUserStore } from '@/store/user';
import { submitCertificationApi } from '@/api/user';
import { ElMessage } from 'element-plus';

const userStore = useUserStore();
const formRef = ref(null);
const loading = ref(false);

const form = reactive({
  identityType: 'STUDENT',
  identityNumber: '',
  realName: '',
});

const rules = {
  identityType: [{ required: true, message: '请选择认证类型' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  identityNumber: [{ required: true, message: '请输入学号或工号', trigger: 'blur' }],
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        await submitCertificationApi(form);
        ElMessage.success('认证信息提交成功！正在更新您的信息...');
        // 成功后刷新用户信息
        await userStore.fetchUserInfo();
      } finally {
        loading.value = false;
      }
    }
  });
};

onMounted(() => {
    // 确保进入页面时有最新的用户信息
    if (!userStore.userInfo) {
        userStore.fetchUserInfo();
    }
})
</script>