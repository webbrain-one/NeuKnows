<!-- /src/views/common/PersonalKB.vue (真正最终版) -->
<template>
  <el-container class="personal-kb-container">
    <el-aside v-if="isMemoryChat" width="250px" class="session-aside">
      <div class="session-header">
        <el-button type="primary" :icon="Plus" @click="createNewSession" style="width: 100%;">新建对话</el-button>
      </div>
      <el-scrollbar class="session-list-scrollbar">
        <div v-if="isLoadingSessions" v-loading="true" style="min-height: 100px;"></div>
        <p v-else-if="sessions.length === 0" class="no-sessions">暂无对话记录</p>
        <ul v-else class="session-list">
          <!-- 修正: key 使用 session.id -->
          <li
            v-for="session in sessions"
            :key="session.id"
            :class="{ active: session.id === currentSessionId && !route.params.sessionId }"
            @click="handleSessionClick(session)"
          >
            <el-icon class="session-type-icon"><component :is="getSessionIcon(session.title)" /></el-icon>
            
            <div class="session-info">
              <!-- 修正: 判断条件使用 session.id -->
              <span 
                v-if="editingSessionId !== session.id" 
                class="session-title"
                @click.stop="startEditingTitle(session)"
              >
                {{ session.title || '无标题对话' }}
              </span>
              <el-input
                v-else
                :ref="el => setInputRef(el, session.id)"
                v-model="editingTitle"
                size="small"
                :loading="isRenaming"
                @blur="submitRename"
                @keydown.enter.prevent="submitRename"
                @click.stop
              />
              <span class="session-time">{{ formatRelativeTime(session.updatedAt) }}</span>
            </div>
            
            <!-- 修正: 传参使用 session.id -->
            <el-popconfirm title="确定删除此对话记录吗？" @confirm.stop="deleteSession(session.id)">
              <template #reference><el-button type="danger" :icon="Delete" size="small" circle plain @click.stop /></template>
            </el-popconfirm>
          </li>
        </ul>
      </el-scrollbar>
    </el-aside>
    <el-main class="chat-main">
      <div v-if="!currentSessionId && isMemoryChat" class="no-session-placeholder">
        <el-empty description="请选择一个会话或新建对话" />
      </div>
      <div v-else class="chat-wrapper">
         <ChatWindow 
           :on-send="handleSendMessage" 
           :initial-messages="currentMessages"
           :is-loading="isQuerying"
           :current-key="currentSessionId"
         />
      </div>
    </el-main>
    <div class="doc-drawer-btn-container">
      <el-button class="doc-drawer-btn" type="primary" :icon="Document" @click="docDrawerVisible = true" circle title="管理个人文档" />
    </div>
    <el-drawer v-model="docDrawerVisible" title="管理个人文档" direction="rtl" size="60%">
      <div class="drawer-content">
        <PersonalKBManager />
      </div>
    </el-drawer>
  </el-container>
</template>

<script setup>
import { ref, onMounted, computed, nextTick, onBeforeUnmount } from 'vue';
import { useUserStore } from '@/store/user';
import ChatWindow from '@/components/chat/ChatWindow.vue';
import PersonalKBManager from '@/components/kb/PersonalKBManager.vue'; 
import { comprehensiveQueryApi, getMySessionsApi, getSessionDetailApi, deleteSessionApi, updateSessionTitleApi } from '@/api/common';
import { Plus, Delete, Document, Message, Camera, Document as ResumeIcon } from '@element-plus/icons-vue'; 
import { ElMessage, ElPopconfirm } from 'element-plus';
import { formatRelativeTime } from '@/utils/formatDate'; 
import { useRoute, useRouter } from 'vue-router'; 

const userStore = useUserStore();
const route = useRoute();
const router = useRouter(); 
const sessions = ref([]);
const isLoadingSessions = ref(false);
const currentSessionId = ref(null);
const currentMessages = ref([]);
const docDrawerVisible = ref(false);
const isQuerying = ref(false);

const editingSessionId = ref(null);
const editingTitle = ref('');
const isRenaming = ref(false);

const inputRefs = new Map();
const setInputRef = (el, sessionId) => {
  if (el) {
    inputRefs.set(sessionId, el);
  }
};
onBeforeUnmount(() => {
  inputRefs.clear();
});

const isMemoryChat = computed(() => ['学生', '管理员'].includes(userStore.userRole));

const getSessionIcon = (title) => {
  if (title?.includes('拍照搜题')) return Camera;
  if (title?.includes('简历分析')) return ResumeIcon; 
  return Message;
};

const handleSessionClick = (session) => {
  // 修正: 使用 session.id
  if (editingSessionId.value === session.id) {
      return;
  }
  const title = session.title || '';
  if (title.includes('拍照搜题')) {
    router.push(`/student/photo-search/${session.id}`);
  } else if (title.includes('简历分析')) {
    router.push(`/student/resume/${session.id}`);
  } else {
    loadSession(session.id);
  }
};

const startEditingTitle = (session) => {
  // 修正: 使用 session.id
  editingSessionId.value = session.id;
  editingTitle.value = session.title;
  nextTick(() => {
    const inputEl = inputRefs.get(session.id);
    inputEl?.focus();
  });
};

const submitRename = async () => {
  // 修正: 使用 session.id
  const originalSession = sessions.value.find(s => s.id === editingSessionId.value);
  if (!editingSessionId.value || !editingTitle.value.trim() || editingTitle.value === originalSession?.title) {
    editingSessionId.value = null;
    editingTitle.value = '';
    return;
  }
  
  isRenaming.value = true;
  try {
    await updateSessionTitleApi(editingSessionId.value, { newTitle: editingTitle.value });
    
    if (originalSession) {
      originalSession.title = editingTitle.value;
    }
    ElMessage.success('标题更新成功');

  } catch (error) {
    if(originalSession) {
      editingTitle.value = originalSession.title;
    }
  } finally {
    isRenaming.value = false;
    editingSessionId.value = null;
    editingTitle.value = '';
  }
};

const deleteSession = async (sessionId) => {
  if (!sessionId) return;
  try { 
    await deleteSessionApi(sessionId); 
    ElMessage.success("会话删除成功"); 
    if(currentSessionId.value === sessionId) { 
      currentSessionId.value = null; 
      currentMessages.value = []; 
    }
    // 修正: 使用 session.id
    sessions.value = sessions.value.filter(s => s.id !== sessionId);
  } catch (error) { 
    ElMessage.error("删除会话失败"); 
  } 
};

const loadSession = async (sessionId) => {
    if (!sessionId || currentSessionId.value === sessionId) return;
    currentSessionId.value = sessionId;
    currentMessages.value = []; 
    isQuerying.value = true; 
    try {
        const detail = await getSessionDetailApi(sessionId);
        currentMessages.value = (detail.messages || []).map(msg => ({
            role: msg.type === 'user' ? 'user' : 'assistant',
            content: msg.content,
            createdAt: msg.createdAt,
            imageUrl: msg.imageUrl
        }));
    } catch (error) {
        ElMessage.error("加载会话详情失败");
        currentSessionId.value = null;
    } finally {
        isQuerying.value = false;
    }
};

const fetchSessions = async () => {
  if (!isMemoryChat.value) return; 
  isLoadingSessions.value = true;
  try {
    const allSessions = await getMySessionsApi();
    if (Array.isArray(allSessions)) {
      // 修正: 过滤条件使用 session.id
      sessions.value = allSessions
        .filter(s => s.id) 
        .sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt));
    } else {
      sessions.value = [];
    }
  } catch (error) {
    sessions.value = [];
  } finally {
    isLoadingSessions.value = false;
  }
};

const createNewSession = () => { 
  if (editingSessionId.value) {
      editingSessionId.value = null;
      editingTitle.value = '';
  }
  currentSessionId.value = 'temp_' + Date.now(); 
  currentMessages.value = []; 
};

const handleSendMessage = async (question) => {
  if (isQuerying.value) return; 
  isQuerying.value = true;
  currentMessages.value.push({ role: 'user', content: question, createdAt: new Date().toISOString() }); 

  try {
    const isNewSession = currentSessionId.value?.startsWith('temp_'); 
    const sessionIdToSend = isMemoryChat.value && !isNewSession ? currentSessionId.value : null;
    
    const response = await comprehensiveQueryApi({
      question,
      sessionId: sessionIdToSend,
    });
    
    currentMessages.value.push({ role: 'assistant', content: response.answer, createdAt: new Date().toISOString() }); 

    // 这里的 response.sessionId 是新接口的规范，保持不变
    if (isMemoryChat.value && response.sessionId) {
        if (isNewSession) {
            currentSessionId.value = response.sessionId;
            setTimeout(fetchSessions, 500); 
        } else {
            // 修正: 使用 session.id 查找
            const session = sessions.value.find(s => s.id === response.sessionId);
            if(session) {
                session.updatedAt = new Date().toISOString();
                sessions.value.sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt));
            }
        }
    }
  } catch (error) {
    currentMessages.value.push({ role: 'assistant', content: '抱歉，当前无法提供答案，请稍后再试。', createdAt: new Date().toISOString() });
  } finally {
    isQuerying.value = false;
  }
};

onMounted(() => {
  if (isMemoryChat.value) {
    fetchSessions().then(() => {
        const urlSessionId = route.params.sessionId || route.query.sessionId;
        if (urlSessionId) {
          loadSession(urlSessionId);
        }
    });
  } else {
    createNewSession();
  }
});

</script>

<style scoped>
/* 样式保持不变 */
.personal-kb-container { position: relative; height: calc(100vh - 100px); }
.session-aside { display: flex; flex-direction: column; border-right: 1px solid #e0e0e0; background-color: #fafafa; }
.session-header { padding: 10px; border-bottom: 1px solid #e0e0e0; flex-shrink: 0; }
.session-list-scrollbar { flex-grow: 1; }
.no-sessions { text-align: center; color: #909399; padding: 20px; font-size: 14px; }
.session-list { list-style: none; padding: 5px; margin: 0; }
.session-list li { display: flex; justify-content: space-between; align-items: center; padding: 10px 12px; cursor: pointer; border-radius: 4px; margin-bottom: 5px; }
.session-list li:hover { background-color: #f0f2f5; }
.session-list li.active { background-color: #ecf5ff; color: #409eff; }
.session-info { flex-grow: 1; display: flex; flex-direction: column; overflow: hidden; margin-right: 10px; }
.session-title { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; font-size: 14px; cursor: text; }
.session-list li.active .session-title { font-weight: bold; }
.session-time { font-size: 12px; color: #909399; margin-top: 2px; }
.session-type-icon { margin-right: 8px; font-size: 16px; color: #606266; flex-shrink: 0; }
.session-list li.active .session-type-icon { color: #409eff; }
.chat-main { padding: 0; display: flex; flex-direction: column; position: relative; }
.chat-wrapper { flex-grow: 1; height: 0; }
.no-session-placeholder { display: flex; justify-content: center; align-items: center; height: 100%; color: #909399; }
.doc-drawer-btn-container { position: absolute; right: 20px; bottom: 80px; z-index: 10; }
.doc-drawer-btn { width: 50px; height: 50px; box-shadow: 0 4px 12px rgba(0,0,0,0.15); }
.drawer-content { padding: 20px; height: 100%; box-sizing: border-box; overflow-y: auto; }
</style>