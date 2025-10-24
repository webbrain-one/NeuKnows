<template>
  <el-card>
    <template #header>用户管理</template>
    
    <!-- 搜索表单 -->
    <el-form :inline="true" :model="searchParams" @submit.native.prevent="handleSearch">
      <el-form-item label="用户名">
        <el-input v-model="searchParams.username" placeholder="按用户名模糊搜索" clearable />
      </el-form-item>
      <el-form-item label="角色">
        <el-select v-model="searchParams.roleName" placeholder="按角色筛选" clearable>
          <el-option label="管理员" value="ROLE_ADMIN" />
          <el-option label="教师" value="ROLE_TEACHER" />
          <el-option label="学生" value="ROLE_STUDENT" />
          <el-option label="游客" value="ROLE_GUEST" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </el-form-item>
    </el-form>

    <!-- 用户表格 -->
    <!-- userList 现在是 computed，因为它是由 paginatedUsers 派生出来的 -->
    <el-table :data="userList" v-loading="isLoading" border stripe>
      <el-table-column prop="userId" label="用户ID" width="180" sortable />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="roleName" label="角色">
        <template #default="{ row }"><el-tag>{{ formatRole(row.roleName) }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="status" label="账户状态">
         <template #default="{ row }"><el-tag :type="row.status === 'ENABLED' ? 'success' : 'danger'">{{ row.status === 'ENABLED' ? '已启用' : '已禁用' }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" sortable />
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="info" @click="handleViewDetails(row)">详情</el-button>
          <el-button size="small" @click="handleEdit(row)">编辑角色</el-button>
          <el-button :type="row.status === 'ENABLED' ? 'danger' : 'success'" size="small" @click="toggleStatus(row)">
             {{ row.status === 'ENABLED' ? '禁用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <!-- 核心修复：将所有属性放到 el-pagination 标签内部，并移除非法注释 -->
    <el-pagination 
      v-if="pagination.total > 0"
      style="margin-top: 20px; justify-content: flex-end;"
      layout="total, sizes, prev, pager, next, jumper"
      :total="pagination.total"
      v-model:current-page="pagination.current"
      v-model:page-size="pagination.size"
      @size-change="pagination.current = 1"  
      @current-change="" 
    />

    <!-- 编辑角色弹窗 -->
    <el-dialog v-model="editDialogVisible" title="修改用户角色" width="500px">
      <el-form label-width="80px">
        <el-form-item label="用户名"><el-input :value="editingUser.username" disabled /></el-form-item>
        <el-form-item label="新角色">
           <el-select v-model="newRoleId" placeholder="请选择新角色" style="width: 100%;">
            <el-option label="管理员" :value="1" />
            <el-option label="教师" :value="2" />
            <el-option label="学生" :value="3" />
            <el-option label="游客" :value="4" />
           </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRoleChange">确认修改</el-button>
      </template>
    </el-dialog>

    <!-- 用户详情弹窗 -->
    <el-dialog v-model="detailDialogVisible" title="用户详细信息" width="700px">
      <div v-if="userDetail" v-loading="isLoadingDetail">
        <el-tabs type="border-card">
          <el-tab-pane label="信息总览">
            <!-- ==================== START: 核心修改 ==================== -->
            <el-descriptions title="基础信息" :column="2" border>
              <el-descriptions-item label="用户ID">{{ userDetail.basicInfo.userId }}</el-descriptions-item>
              <el-descriptions-item label="用户名">{{ userDetail.basicInfo.username }}</el-descriptions-item>
              <el-descriptions-item label="角色">{{ formatRole(userDetail.basicInfo.roleName) }}</el-descriptions-item>
              <el-descriptions-item label="账户状态">
                <el-tag :type="userDetail.basicInfo.status === 'ENABLED' ? 'success' : 'danger'">
                  {{ formatStatus(userDetail.basicInfo.status) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="注册时间" :span="2">{{ userDetail.basicInfo.createdAt }}</el-descriptions-item>
            </el-descriptions>
            
            <el-descriptions title="个人档案" :column="2" border style="margin-top: 20px;">
              <el-descriptions-item label="头像">
                <!-- 使用我们之前创建的认证图片组件来显示头像 -->
                <AuthenticatedImage 
                    v-if="userDetail.profileInfo.avatarUrl" 
                    :src="userDetail.profileInfo.avatarUrl" 
                    class="detail-avatar"
                />
                <span v-else>未设置</span>
              </el-descriptions-item>
              <el-descriptions-item label="邮箱">{{ userDetail.profileInfo.email || '未提供' }}</el-descriptions-item>
              <el-descriptions-item label="认证状态">
                  <el-tag :type="getCertificationStatusType(userDetail.profileInfo.certificationStatus)">
                    {{ formatCertificationStatus(userDetail.profileInfo.certificationStatus) }}
                  </el-tag>
              </el-descriptions-item>
              <!-- 只有认证用户才显示这些信息 -->
              <template v-if="userDetail.profileInfo.certificationStatus === 'VERIFIED'">
                  <el-descriptions-item label="真实姓名">{{ userDetail.profileInfo.realName || '未提供' }}</el-descriptions-item>
                  <el-descriptions-item label="学号/工号">{{ userDetail.profileInfo.studentId || userDetail.profileInfo.teacherId || '未提供' }}</el-descriptions-item>
                  <el-descriptions-item label="性别">{{ userDetail.profileInfo.gender || '未提供' }}</el-descriptions-item>
                  <el-descriptions-item label="院系">{{ userDetail.profileInfo.department || '未提供' }}</el-descriptions-item>
                  <el-descriptions-item label="学生类别" v-if="userDetail.profileInfo.studentType">{{ userDetail.profileInfo.studentType }}</el-descriptions-item>
              </template>
            </el-descriptions>
            
             <el-descriptions title="技术偏好" :column="2" border style="margin-top: 20px;">
              <el-descriptions-item label="偏好提供商">{{ userDetail.profileInfo.preferredProvider || '系统默认' }}</el-descriptions-item>
              <el-descriptions-item label="偏好模型">{{ userDetail.profileInfo.preferredModelName || '系统默认' }}</el-descriptions-item>
            </el-descriptions>
            <!-- ==================== END: 核心修改 ==================== -->
          </el-tab-pane>
          <el-tab-pane label="API Key 配置">
            <el-table :data="userDetail.apiKeys" size="small" empty-text="该用户未配置任何个人 API Key">
              <el-table-column prop="providerName" label="服务商" />
              <el-table-column prop="isEnabled" label="启用状态">
                <template #default="{ row }"><el-tag :type="row.isEnabled ? 'success' : 'info'">{{ row.isEnabled ? '已启用' : '已禁用' }}</el-tag></template>
              </el-table-column>
              <el-table-column prop="updatedAt" label="最后更新" />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch } from 'vue'; // 导入 computed 和 watch
import { getUsersApi, getUserByIdApi, updateUserRoleApi, updateUserStatusApi } from '@/api/admin';
import { ElMessage, ElMessageBox } from 'element-plus';
// ==================== START: 核心修改 ====================
// 1. 导入 AuthenticatedImage 组件
import AuthenticatedImage from '@/components/chat/AuthenticatedImage.vue';
// ==================== END: 核心修改 ====================
// --- 新增状态：存储所有从后端获取的用户 ---
const allFetchedUsers = ref([]); 

const isLoading = ref(false); // 仅用于表示从 API 获取全部数据时的加载状态
const searchParams = reactive({ username: '', roleName: '' });
const pagination = reactive({ total: 0, current: 1, size: 10 });
const editDialogVisible = ref(false);
const editingUser = ref({});
const newRoleId = ref(null);

const detailDialogVisible = ref(false);
const isLoadingDetail = ref(false);
const userDetail = ref(null);

// --- 核心修改：计算属性用于筛选和分页 ---

// 1. 过滤用户：根据搜索参数从所有用户中筛选
const filteredUsers = computed(() => {
  let tempUsers = allFetchedUsers.value;

  if (searchParams.username) {
    const lowerUsername = searchParams.username.toLowerCase();
    tempUsers = tempUsers.filter(user => user.username.toLowerCase().includes(lowerUsername));
  }
  if (searchParams.roleName) {
    tempUsers = tempUsers.filter(user => user.roleName === searchParams.roleName);
  }
  // 按照注册时间倒序，这是在前端进行的排序
  // 如果后端在 fetchAllUsers 阶段已经排好序，这里可以省略，但前端再排一次更保险
  tempUsers.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  
  return tempUsers;
});

// 2. 分页用户：从过滤后的用户中取出当前页的数据
const paginatedUsers = computed(() => {
  const start = (pagination.current - 1) * pagination.size;
  const end = start + pagination.size;
  return filteredUsers.value.slice(start, end);
});

// 3. userList 绑定到 el-table，现在是 paginatedUsers 的结果
const userList = computed(() => paginatedUsers.value);

// --- 监听 filteredUsers 变化，更新分页总数 ---
watch(filteredUsers, (newFilteredUsers) => {
  pagination.total = newFilteredUsers.length;
  // 如果当前页码超出了新的总页数，则调整页码
  const totalPages = Math.ceil(newFilteredUsers.length / pagination.size) || 1; // 至少1页
  if (pagination.current > totalPages) {
    pagination.current = totalPages;
  }
}, { immediate: true }); // 立即执行一次，以设置初始 total

// --- 核心修改：一次性从 API 获取所有用户数据 ---
// 位于 src/views/admin/UserManagement.vue
const fetchAllUsers = async () => {
  isLoading.value = true;
  try {
    const response = await getUsersApi({ page: 0, size: 99999, sort: 'createdAt,asc' }); 
    allFetchedUsers.value = response.content;
  } catch (error) {
    console.error("Failed to fetch all users from API:", error);
    allFetchedUsers.value = [];
  } finally {
    isLoading.value = false;
  }
};

// --- 搜索操作不再调用 API ---
const handleSearch = () => {
  pagination.current = 1; // 重置到第一页，计算属性会自动响应
  // 此时无需再次调用 fetchAllUsers，因为 filteredUsers 会自动重新计算
};

// --- 分页大小改变时，回到第一页 ---
// @size-change="pagination.current = 1" 已经在模板中实现

// --- 其他操作，成功后需要重新获取所有用户数据以保持同步 ---
const submitRoleChange = async () => {
    if (!editingUser.value.userId || newRoleId.value === null) {
        ElMessage.warning('请选择一个新的角色');
        return;
    }
    try {
        await updateUserRoleApi(editingUser.value.userId, { newRoleId: newRoleId.value });
        ElMessage.success('用户角色修改成功');
        editDialogVisible.value = false;
        await fetchAllUsers(); // 重新获取所有用户数据以同步最新状态
    } catch(error) {
        console.error('Failed to update user role', error);
        ElMessage.error('修改用户角色失败');
    }
};

const toggleStatus = (user) => {
    const newStatus = user.status === 'ENABLED' ? 'DISABLED' : 'ENABLED';
    const actionText = newStatus === 'ENABLED' ? '启用' : '禁用';
    ElMessageBox.confirm(`确定要${actionText}用户 "${user.username}" 吗?`, '确认操作', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
    }).then(async () => {
        try {
            await updateUserStatusApi(user.userId, { newStatus: newStatus });
            ElMessage.success(`用户已${actionText}`);
            await fetchAllUsers(); // 重新获取所有用户数据以同步最新状态
        } catch(error) {
            console.error('Failed to toggle user status', error);
            ElMessage.error('操作失败');
        }
    }).catch(() => {
      // 用户点击取消，无需操作
    });
};

// ==================== START: 核心修改 ====================
// 2. 新增格式化函数
const formatRole = (roleName) => {
    const roleMap = { 'ROLE_ADMIN': '管理员', 'ROLE_TEACHER': '教师', 'ROLE_STUDENT': '学生', 'ROLE_GUEST': '游客' };
    return roleMap[roleName] || '未知';
};

const formatStatus = (status) => {
    const statusMap = { 'ENABLED': '已启用', 'DISABLED': '已禁用', 'PENDING_VERIFICATION': '待认证' };
    return statusMap[status] || '未知';
};

const formatCertificationStatus = (status) => {
    const statusMap = { 'NOT_CERTIFIED': '未认证', 'PENDING': '审核中', 'VERIFIED': '已认证', 'FAILED': '认证失败' };
    return statusMap[status] || '未知';
};

const getCertificationStatusType = (status) => {
    const typeMap = { 'NOT_CERTIFIED': 'info', 'PENDING': 'warning', 'VERIFIED': 'success', 'FAILED': 'danger' };
    return typeMap[status] || 'info';
};
// ==================== END: 核心修改 ====================

const handleEdit = (user) => {
  editingUser.value = { ...user };
  const roleIdMap = { 'ROLE_ADMIN': 1, 'ROLE_TEACHER': 2, 'ROLE_STUDENT': 3, 'ROLE_GUEST': 4 };
  newRoleId.value = roleIdMap[user.roleName] || null;
  editDialogVisible.value = true;
};

const handleViewDetails = async (user) => {
    detailDialogVisible.value = true;
    isLoadingDetail.value = true;
    userDetail.value = null; // 清空旧数据
    try {
        const responseData = await getUserByIdApi(user.userId);
        userDetail.value = responseData;
    } catch (error) {
        console.error("Failed to fetch user details:", error);
        ElMessage.error('获取用户详情失败');
        detailDialogVisible.value = false;
    } finally {
        isLoadingDetail.value = false;
    }
};

// --- 组件挂载时，获取所有用户数据 ---
onMounted(() => {
  fetchAllUsers();
});
</script>

<style scoped>
/* 可以在这里添加一些自定义样式 */
.detail-avatar {
    width: 60px;
    height: 60px;
    border-radius: 50%;
}
</style>