<template>
  <div>
    <el-row :gutter="20">
      <!-- 左侧：个人资料展示与修改 -->
      <el-col :span="10">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>个人资料</span>
              <el-button type="primary" link @click="toggleEditProfile">
                {{ isEditingProfile ? '取消编辑' : '编辑资料' }}
              </el-button>
            </div>
          </template>

          <!-- 头像上传区域 -->
          <div class="avatar-uploader-container">
            <el-upload
              class="avatar-uploader"
              action="#"
              :show-file-list="false"
              :http-request="handleAvatarUploadRequest"
              :before-upload="beforeAvatarUpload"
              :disabled="!isEditingProfile"
            >
              <!-- 头像显示：优先显示本地预览图，否则显示已有的头像URL，再否则显示默认图标 -->
              <el-avatar :size="100" :src="currentAvatarPreviewUrl">
                <el-icon :size="50"><UserFilled /></el-icon>
              </el-avatar>
              <div v-if="isEditingProfile" class="avatar-uploader-icon">
                <el-icon><Plus /></el-icon>
              </div>
            </el-upload>
            <p v-if="isEditingProfile" class="tip">点击头像更换</p>
          </div>

          <!-- 资料表单 -->
          <el-form :model="profileForm" :rules="profileRules" ref="profileFormRef" label-width="100px" style="margin-top: 20px;">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="profileForm.username" :disabled="!isEditingProfile" />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input :value="userStore.userInfo?.email" disabled />
            </el-form-item>
            <el-form-item label="角色">
              <el-input :value="userStore.userInfo?.role" disabled />
            </el-form-item>




            <!-- ==================== START: 核心修改 ==================== -->
            <!-- 仅在用户为“学生”且已认证时显示额外信息 -->
            <template v-if="isVerifiedStudent">
              <el-form-item label="真实姓名">
                <el-input :value="userStore.userInfo?.realName" disabled />
              </el-form-item>
              <el-form-item label="学号">
                <el-input :value="userStore.userInfo?.studentId" disabled />
              </el-form-item>
              <!-- ==================== START: 核心修改 ==================== -->
              <el-form-item label="性别">
                <!-- 调用新的格式化函数 -->
                <el-input :value="formatGender(userStore.userInfo?.gender)" disabled />
              </el-form-item>
              <el-form-item label="院系">
                <el-input :value="userStore.userInfo?.department || '未提供'" disabled />
              </el-form-item>
              <el-form-item label="学生类别">
                <!-- 调用新的格式化函数 -->
                <el-input :value="formatStudentType(userStore.userInfo?.studentType)" disabled />
              </el-form-item>
              <!-- ==================== END: 核心修改 ==================== -->
            </template>
            <!-- 当用户为“教师”且已认证时 -->
            <template v-else-if="isVerifiedTeacher">
                <el-form-item label="真实姓名">
                    <el-input :value="userStore.userInfo?.realName" disabled />
                </el-form-item>
                <el-form-item label="工号">
                    <el-input :value="userStore.userInfo?.teacherId" disabled />
                </el-form-item>
            </template>
            <!-- ==================== END: 核心修改 ==================== -->




          </el-form>

          <el-form-item v-if="isEditingProfile">
            <el-button type="primary" @click="handleUpdateProfile" :loading="isSavingProfile">保存资料</el-button>
          </el-form-item>
        </el-card>
        
        <el-card style="margin-top: 20px;">
          <template #header>安全设置</template>
          <div class="setting-item">
            <span>登录密码</span>
            <el-button type="primary" link @click="passwordDialogVisible = true">修改密码</el-button>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：大模型配置中心 (保持不变) -->
      <el-col :span="14">
        <el-card>
          <template #header>大模型配置中心</template>
          <el-form :model="configForm" ref="configFormRef" label-width="120px">
            <el-form-item label="选择提供商" prop="providerName">
              <el-select v-model="configForm.providerName" placeholder="请选择要配置的提供商" style="width: 100%;" @change="onProviderChange">
                <el-option v-for="p in providers" :key="p.value" :label="p.label" :value="p.value" />
              </el-select>
            </el-form-item>
            <div v-if="configForm.providerName">
              <el-divider />
              <el-form-item label="API Key">
                <el-input v-model="configForm.apiKey" :placeholder="apiKeyPlaceholder" show-password />
              </el-form-item>
              <el-form-item label="启用此Key">
                <el-switch v-model="configForm.isEnabled" />
              </el-form-item>

              <el-form-item>
                <!-- ==================== START: 核心修改 1 ==================== -->
                <!-- 拆分出独立的“保存API Key”按钮 -->
                <el-button type="primary" @click="handleSaveApiKey" :loading="isSavingKey">保存API Key</el-button>
                <!-- ==================== END: 核心修改 1 ==================== -->
              </el-form-item>


              <el-form-item label="选择偏好模型">
                <el-select v-model="configForm.modelName" placeholder="选择一个模型作为您的偏好" style="width: 100%;" clearable>
                  <el-option v-for="model in availableModels" :key="model" :label="model" :value="model" />
                </el-select>
              </el-form-item>
              <el-divider />
              <el-form-item>
                <!-- ==================== START: 核心修改 2 ==================== -->
                <!-- 拆分出独立的“保存偏好”和“清除偏好”按钮 -->
                <el-button type="success" @click="handleUpdatePreference" :loading="isSavingPref">设为偏好</el-button>
                <el-button @click="clearPreference" :loading="isSavingPref">清除偏好</el-button>
                <!-- ==================== END: 核心修改 2 ==================== -->
              </el-form-item>
            </div>
            <el-empty v-else description="请先从上方选择一个提供商进行配置"></el-empty>
          </el-form>
        </el-card>
      </el-col>
    </el-row>

    <!-- 修改密码弹窗 -->
    <el-dialog v-model="passwordDialogVisible" title="修改密码" width="500px" @closed="resetPasswordForm">
      <el-form :model="passwordForm" :rules="passwordRules" ref="passwordFormRef" label-width="100px">
        <el-form-item label="当前密码" prop="currentPassword">
          <el-input v-model="passwordForm.currentPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleChangePassword" :loading="isChangingPassword">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch, onBeforeUnmount } from 'vue';
import { useUserStore } from '@/store/user';
import {
  getApiKeysApi,
  saveApiKeyApi,
  updateUserPreferenceApi,
  uploadAvatarApi,
  updateProfileApi,
  changePasswordApi,
} from '@/api/user';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, UserFilled } from '@element-plus/icons-vue';
import request from '@/api/index'; // 引入axios实例，用于获取baseURL
import { processBackendAssetUrlForDisplay } from '@/utils/assetUrlProcessor'; 

// --- Pinia Store 实例 ---
const userStore = useUserStore();

// --- 全局URL处理相关 ---
// 从 Axios 实例的 baseURL 中提取出 Origin，例如 http://localhost:8080 或 http://172.18.37.208:8080
const baseOrigin = new URL(request.defaults.baseURL).origin;

// 用于存储用户选择的本地图片文件（Blob URL），仅用于即时预览
const localAvatarPreviewUrl = ref(null);

/**
 * 计算属性：决定头像显示哪个URL
 * 优先级：本地预览URL > 经过处理的后端头像URL > 默认空字符串（显示图标）
 */
const currentAvatarPreviewUrl = computed(() => {
  // ！！这里调用新的公共函数处理 profileForm.avatarUrl
  return localAvatarPreviewUrl.value || processBackendAssetUrlForDisplay(profileForm.avatarUrl) || '';
});

/**
 * 辅助函数：将后端返回的头像URL处理为可直接用于前端<img>标签的URL
 * 主要处理：将localhost替换为实际IP，或将相对路径拼接为完整URL。
 * @param {string | null | undefined} backendUrl 后端返回的头像URL字符串
 * @returns {string | null} 处理后的URL，可直接用于<img>标签
 */


// --- 个人资料修改相关状态和逻辑 ---
const isEditingProfile = ref(false); // 是否处于编辑模式
const isSavingProfile = ref(false); // 保存资料时加载状态
const profileFormRef = ref(null); // 表单引用，用于校验和重置
const profileForm = reactive({
  username: '',
  // avatarUrl 存储的是后端返回的原始URL格式（例如 "/avatars/xxx.png" 或 "http://ip:port/avatars/xxx.png"）
  // 这个值会直接用于提交给 updateProfileApi
  avatarUrl: null, 
});

// 用于保存原始数据，以便取消编辑时恢复
let originalProfile = { username: '', avatarUrl: null }; // 这里的 avatarUrl 也是后端返回的原始URL格式


// ==================== START: 核心修改 ====================
// 新增：格式化函数
/**
 * 格式化性别
 * @param {string} gender - 后端返回的性别枚举值 (MALE, FEMALE, UNKNOWN)
 * @returns {string} - 对应的中文文本
 */
const formatGender = (gender) => {
    const genderMap = {
        'MALE': '男',
        'FEMALE': '女',
        'UNKNOWN': '未知'
    };
    return genderMap[gender] || '未提供';
};

/**
 * 格式化学生类别
 * @param {string} studentType - 后端返回的学生类别枚举值 (UNDERGRADUATE, GRADUATE, DOCTORAL)
 * @returns {string} - 对应的中文文本
 */
const formatStudentType = (studentType) => {
    const typeMap = {
        'UNDERGRADUATE': '本科生',
        'GRADUATE': '硕士研究生',
        'DOCTORAL': '博士研究生'
    };
    return typeMap[studentType] || '未提供';
};
// ==================== END: 核心修改 ====================




// ==================== START: 核心修改 ====================
// 新增计算属性，用于判断用户身份
const isVerifiedStudent = computed(() => {
    return userStore.userInfo?.role === '学生' && userStore.userInfo?.certificationStatus === 'VERIFIED';
});
const isVerifiedTeacher = computed(() => {
    return userStore.userInfo?.role === '教师' && userStore.userInfo?.certificationStatus === 'VERIFIED';
});
// ==================== END: 核心修改 ====================




// 监听 userStore.userInfo 的变化，自动更新表单数据
watch(() => userStore.userInfo, (newInfo) => {
  if (newInfo) {
    profileForm.username = newInfo.username;
    // ！！这里赋值 profileForm.avatarUrl 为后端返回的原始URL
    profileForm.avatarUrl = newInfo.avatarUrl; 
    
    // 更新原始数据副本
    originalProfile.username = newInfo.username;
    originalProfile.avatarUrl = newInfo.avatarUrl; 
  }
}, { immediate: true, deep: true }); 
/**
 * 切换编辑模式
 */
const toggleEditProfile = () => {
  isEditingProfile.value = !isEditingProfile.value;
  // 如果是取消编辑，则恢复原始数据
  if (!isEditingProfile.value) {
    profileForm.username = originalProfile.username;
    profileForm.avatarUrl = originalProfile.avatarUrl; // 恢复到后端提供的原始头像URL
    
    // 释放可能存在的本地预览URL，避免内存泄漏
    if (localAvatarPreviewUrl.value) {
      URL.revokeObjectURL(localAvatarPreviewUrl.value);
      localAvatarPreviewUrl.value = null;
    }
    // 强制重置表单校验状态，清除错误提示
    profileFormRef.value?.clearValidate();
  }
};

/**
 * 头像上传前的校验
 * @param {File} rawFile 待上传的文件对象
 * @returns {boolean} 是否允许上传
 */
const beforeAvatarUpload = (rawFile) => {
  const isJpgOrPng = rawFile.type === 'image/jpeg' || rawFile.type === 'image/png';
  const isLt2M = rawFile.size / 1024 / 1024 < 2; // 限制2MB
  if (!isJpgOrPng) {
    ElMessage.error('头像图片只能是 JPG/PNG 格式!');
    return false;
  }
  if (!isLt2M) {
    ElMessage.error('头像图片大小不能超过 2MB!');
    return false;
  }
  
  // 释放旧的本地预览URL，避免内存泄漏
  if (localAvatarPreviewUrl.value) {
    URL.revokeObjectURL(localAvatarPreviewUrl.value);
  }
  // 创建新的本地预览URL并赋值给localAvatarPreviewUrl
  localAvatarPreviewUrl.value = URL.createObjectURL(rawFile);
  
  return true; // 返回 true，Element Plus 才会执行 http-request 指定的函数
};

/**
 * 处理头像上传请求 (由 Element Plus 的 :http-request 触发)
 * 职责：上传文件，获取后端返回的图片URL，并更新profileForm.avatarUrl为【后端可识别】的URL
 * @param {object} options 包含 file 属性的对象
 */
const handleAvatarUploadRequest = async (options) => {
  try {
    const res = await uploadAvatarApi(options.file); // 调用上传头像API
    if (res && res.avatarUrl) {
      // res.avatarUrl 是后端返回的原始URL (例如 "http://localhost:8080/avatars/...")
      // 我们将这个原始URL保存到 profileForm.avatarUrl，因为它代表了服务器上这个文件的“身份”
      // currentAvatarPreviewUrl 会在需要显示时，通过 processBackendAvatarUrl 自动将其转换为可显示URL
      profileForm.avatarUrl = res.avatarUrl; 
      ElMessage.info('新头像已预览，请点击下方“保存资料”以应用更改。');
    } else {
      ElMessage.error('上传成功，但未返回有效的头像地址。');
    }
  } catch (error) {
    console.error('头像上传失败:', error);
  }
};

/**
 * 处理保存个人资料
 * 职责：将修改后的用户名和头像路径提交给后端
 */
const handleUpdateProfile = async () => {
  if (!profileFormRef.value) return;
  await profileFormRef.value.validate(async (valid) => {
    if (valid) {
      isSavingProfile.value = true;
      try {
        let avatarUrlToSubmit = null;
        // 只有当 profileForm.avatarUrl 存在且不是 blob: URL (本地预览图) 时才处理提交
        if (profileForm.avatarUrl && !profileForm.avatarUrl.startsWith('blob:')) {
            // avatarUrlToSubmit 直接是 profileForm.avatarUrl，因为我们期望它存储的就是后端接受的原始标识符
            avatarUrlToSubmit = profileForm.avatarUrl; 
        }
        
        const dataToUpdate = {
          username: profileForm.username,
          avatarUrl: avatarUrlToSubmit, 
        };

        const response = await updateProfileApi(dataToUpdate);
        
        if (response.accessToken) {
          userStore.setToken(response.accessToken);
        }
        
        // 重新获取用户最新信息，刷新 Store，确保 UI 同步
        await userStore.fetchUserInfo();
        
        ElMessage.success('个人资料更新成功！');
        isEditingProfile.value = false; 
        
        // 成功保存后，释放可能存在的本地预览URL
        if (localAvatarPreviewUrl.value) {
            URL.revokeObjectURL(localAvatarPreviewUrl.value);
            localAvatarPreviewUrl.value = null;
        }

      } catch(error) {
        console.error('更新个人资料失败:', error);
      } finally {
        isSavingProfile.value = false;
      }
    }
  });
};

// --- 密码修改相关状态和逻辑 --- (保持不变)
const passwordDialogVisible = ref(false);
const isChangingPassword = ref(false);
const passwordFormRef = ref(null);
const passwordForm = reactive({
  currentPassword: '', newPassword: '', confirmPassword: ''
});

const validatePass2 = (rule, value, callback) => {
  if (value === '') callback(new Error('请再次输入新密码'));
  else if (value !== passwordForm.newPassword) callback(new Error("两次输入的新密码不一致!"));
  else callback();
};

const passwordRules = reactive({
  currentPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' }, 
    { min: 6, max: 20, message: '密码长度应在6-20个字符之间', trigger: 'blur' },
  ],
  confirmPassword: [{ required: true, validator: validatePass2, trigger: 'blur' }],
});

const resetPasswordForm = () => { passwordFormRef.value?.resetFields(); };

const handleChangePassword = async () => {
  if (!passwordFormRef.value) return;
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      isChangingPassword.value = true;
      try {
        await changePasswordApi(passwordForm);
        ElMessage.success('密码修改成功！');
        passwordDialogVisible.value = false;
        
        ElMessageBox.alert('密码已成功修改，请重新登录。', '提示', {
          confirmButtonText: '确定', type: 'success',
          callback: () => { userStore.logout(); },
        });
      } catch(error) {
        console.error('修改密码失败:', error);
      } finally {
        isChangingPassword.value = false;
      }
    }
  });
};

// --- 大模型配置中心逻辑 (保持不变) ---
const isSavingKey = ref(false); // 保存API Key时的加载状态
const isSavingPref = ref(false); // 保存模型偏好时的加载状态
const configForm = reactive({ providerName: '', apiKey: '', isEnabled: true, modelName: null });
const apiKeysConfig = ref([]);

const supportedModels = { 
  GEMINI: ['gemini-2.5-pro', 'gemini-2.5-flash'], OPENAI: ['gpt-4o', 'gpt-4.1', 'o3'], 
  MOONSHOT: ['moonshot-v1-8k', 'moonshot-v1-32k', 'moonshot-v1-128k'], 
  DEEPSEEK: ['deepseek-chat', 'deepseek-reasoner', 'deepseek-coder'] 
};
const providers = Object.keys(supportedModels).map(key => ({ 
  label: { GEMINI: 'Google Gemini', OPENAI: 'OpenAI', MOONSHOT: '零一万物 (Moonshot)', DEEPSEEK: '深度求索 (DeepSeek)' }[key] || key, 
  value: key 
}));

const apiKeyPlaceholder = computed(() => { 
  const existingKey = apiKeysConfig.value.find(k => k.providerName === configForm.providerName); 
  return existingKey ? '已存在Key，留空则不修改' : '请输入您的API Key'; 
});

const availableModels = computed(() => {
  return configForm.providerName ? supportedModels[configForm.providerName] || [] : [];
});

const getProviderLabel = (value) => {
  return providers.find(p => p.value === value)?.label || value;
};



// 当提供商变化时，更新表单的逻辑
const onProviderChange = (providerName) => { 
  // 清空API Key输入框，以便用户输入新的Key
  configForm.apiKey = '';
  
  if (!providerName) { 
    configForm.isEnabled = true; 
    configForm.modelName = null;
    return;
  }
  
  // 更新“启用”开关的状态
  const existingKey = apiKeysConfig.value.find(k => k.providerName === providerName); 
  configForm.isEnabled = existingKey ? existingKey.isEnabled : true; 
  
  // 更新“偏好模型”下拉框的选中值
  if (userStore.userInfo?.preferredProvider === providerName) {
    configForm.modelName = userStore.userInfo.preferredModelName;
  } else {
    // 如果切换到了一个非偏好的提供商，则清空模型选择
    configForm.modelName = null;
  }
};

// 新增：只处理保存 API Key 的函数
const handleSaveApiKey = async () => { 
  if (!configForm.providerName) {
    ElMessage.warning('请先选择一个提供商');
    return;
  }
  
  isSavingKey.value = true;
  try { 
    const apiKeyData = { 
      providerName: configForm.providerName, 
      isEnabled: configForm.isEnabled 
    }; 
    // 只有当用户输入了新的apiKey时，才将其包含在请求体中
    if (configForm.apiKey) {
      apiKeyData.apiKey = configForm.apiKey;
    }
    
    await saveApiKeyApi(apiKeyData); 
    ElMessage.success(`${getProviderLabel(configForm.providerName)} 的API Key配置已保存！`); 
    
    // 成功后，重新获取最新的API Key配置，并清空输入框
    await fetchApiKeys();
    configForm.apiKey = '';

  } catch(error) {
    // 错误已由 axios 拦截器处理
  } finally { 
    isSavingKey.value = false; 
  } 
};


// 新增：只处理更新模型偏好的函数
const handleUpdatePreference = async () => {
    if (!configForm.providerName) {
        ElMessage.warning('请先选择一个提供商');
        return;
    }
    if (!configForm.modelName) {
        ElMessage.warning('请选择一个偏好模型');
        return;
    }

    isSavingPref.value = true;
    try {
        const prefData = { 
            providerName: configForm.providerName, 
            modelName: configForm.modelName 
        };
        await updateUserPreferenceApi(prefData);
        ElMessage.success(`模型偏好已更新为: ${configForm.modelName}`);
        // 成功后，需要更新 Pinia store 中的用户信息，以同步UI
        await userStore.fetchUserInfo();
    } catch(error) {
        // 错误已由 axios 拦截器处理
    } finally {
        isSavingPref.value = false;
    }
};


const handleSave = async () => { 
  if (!configForm.providerName) return ElMessage.warning('请先选择一个提供商');
  isSaving.value = true; 
  try { 
    const apiKeyData = { providerName: configForm.providerName, isEnabled: configForm.isEnabled }; 
    if (configForm.apiKey) apiKeyData.apiKey = configForm.apiKey;
    await saveApiKeyApi(apiKeyData); 

    const prefData = { 
      providerName: configForm.modelName ? configForm.providerName : null, 
      modelName: configForm.modelName 
    }; 
    await updateUserPreferenceApi(prefData); 
    
    ElMessage.success(`${getProviderLabel(configForm.providerName)} 的设置已保存！`); 
    await fetchInitialData(); 
  } catch(error) {
    console.error('保存大模型配置失败:', error);
  } finally { 
    isSaving.value = false; 
  } 
};

// 修改：清除偏好设置的函数
const clearPreference = async () => { 
  // 只有当用户确实有偏好时，才执行清除操作
  if (!userStore.userInfo?.preferredProvider) {
    ElMessage.info('您当前没有设置任何模型偏好。');
    return;
  }
  isSavingPref.value = true; 
  try { 
    await updateUserPreferenceApi({ providerName: null, modelName: null });
    ElMessage.success('模型偏好已清除。'); 
    
    // 成功后，更新 Pinia store 和表单状态
    await userStore.fetchUserInfo();
    if (configForm.providerName === userStore.userInfo?.preferredProvider) {
        configForm.modelName = null;
    }
  } catch(error) {
    // 错误已由 axios 拦截器处理
  } finally { 
    isSavingPref.value = false; 
  } 
};


// 新增：只获取API Key配置的函数
const fetchApiKeys = async () => {
    try {
        apiKeysConfig.value = await getApiKeysApi();
    } catch (error) {
        console.error("获取API Key配置失败:", error);
    }
};

// 修改：页面初始化的数据获取逻辑
const fetchInitialData = async () => {
  // 并行获取用户信息和API Key配置
  await Promise.all([
      userStore.fetchUserInfo(),
      fetchApiKeys()
  ]);
  
  // 在数据都获取完毕后，初始化表单
  if (userStore.userInfo?.preferredProvider) {
    configForm.providerName = userStore.userInfo.preferredProvider;
    onProviderChange(configForm.providerName); // 触发一次，以设置正确的模型和启用状态
  }
};

// 组件挂载时调用初始化函数
onMounted(fetchInitialData);

// 组件卸载前，释放可能存在的本地预览URL
onBeforeUnmount(() => {
    if (localAvatarPreviewUrl.value) {
        URL.revokeObjectURL(localAvatarPreviewUrl.value);
        localAvatarPreviewUrl.value = null;
    }
});
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.avatar-uploader-container { text-align: center; margin-bottom: 20px; }
.avatar-uploader { position: relative; display: inline-block; border-radius: 50%; overflow: hidden; border: 1px dashed var(--el-border-color); transition: border-color 0.3s; }
.avatar-uploader:hover { border-color: var(--el-color-primary); }
/* el-avatar 内部通常是 img 标签，这个样式会直接作用到 img 上 */
.el-avatar { object-fit: cover; } /* 确保图片覆盖整个圆形区域 */
.avatar-uploader .el-avatar { transition: filter 0.3s; display: flex; justify-content: center; align-items: center; }
.avatar-uploader:hover .el-avatar { filter: brightness(0.7); }
/* 禁用状态下样式 */
.avatar-uploader[disabled] { cursor: not-allowed; border-color: var(--el-border-color-lighter); }
.avatar-uploader[disabled]:hover .el-avatar { filter: none; } /* 禁用时hover不应有效果 */

.avatar-uploader-icon { 
  position: absolute; top: 0; left: 0; width: 100%; height: 100%; display: flex; justify-content: center; align-items: center; 
  color: #fff; font-size: 28px; opacity: 0; transition: opacity 0.3s; background-color: rgba(0,0,0,0.5); cursor: pointer; 
}
.avatar-uploader:hover .avatar-uploader-icon { opacity: 1; }
/* 禁用状态下hover图标也不显示 */
.avatar-uploader[disabled]:hover .avatar-uploader-icon { opacity: 0; } 

.tip { font-size: 12px; color: #909399; margin-top: 8px; }
.setting-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 5px; border-bottom: 1px solid var(--el-border-color-lighter); font-size: 14px; }
.setting-item:last-child { border-bottom: none; }
</style>