<template>
  <div>
    <el-alert 
      title="教务问答说明" 
      type="info" 
      description="请先上传您的个人教务文件。系统会对文件进行异步处理，处理完成后即可在下方进行提问。" 
      show-icon 
      :closable="false"
      style="margin-bottom: 20px;"
    />
    
    <!-- 文件列表 -->
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的教务文件</span>
          <!-- ==================== START: 核心修改 1 ==================== -->
          <div>
            <!-- 批量删除按钮，仅在有选中项时显示 -->
            <el-button
              v-if="selectedDocs.length > 0"
              type="danger"
              :icon="Delete"
              @click="handleBatchDelete"
              style="margin-right: 12px;"
            >
              批量删除 ({{ selectedDocs.length }})
            </el-button>
            <el-upload
              :show-file-list="false"
              :http-request="handleUpload"
              style="display: inline-block;"
            >
              <el-button type="primary" :loading="isUploading">
                <el-icon><Upload /></el-icon> 上传新文件
              </el-button>
            </el-upload>
          </div>
          <!-- ==================== END: 核心修改 1 ==================== -->
        </div>
      </template>
      <!-- ==================== START: 核心修改 2 ==================== -->
      <!-- 为表格添加 @selection-change 事件 -->
      <el-table :data="documents" v-loading="isLoadingList" @selection-change="handleSelectionChange" empty-text="您还未上传任何教务文件">
        <!-- 添加多选列 -->
        <el-table-column type="selection" width="55" />
      <!-- ==================== END: 核心修改 2 ==================== -->
        <el-table-column prop="fileName" label="文件名" />
        <el-table-column prop="processingStatus" label="处理状态">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.processingStatus)">
              {{ getStatusText(row.processingStatus) }}
              <el-icon v-if="isProcessing(row.processingStatus)" class="is-loading" style="margin-left: 5px;">
                <Loading />
              </el-icon>
            </el-tag>
            <el-tooltip v-if="row.processingStatus === 'FAILED'" :content="row.errorMessage" placement="top">
                <el-icon style="margin-left: 5px; cursor: pointer;"><WarningFilled /></el-icon>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="上传时间" />
        <el-table-column label="操作">
            <template #default="{ row }">
              <el-popconfirm title="确定要删除这个文件吗？" @confirm="handleDelete(row.id)">
                <template #reference>
                   <el-button type="danger" size="small" :loading="row.isDeleting">删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
      </el-table>
    </el-card>

    <el-divider />

    <!-- 问答区 (保持不变) -->
    <el-card>
      <template #header>开始提问</template>
      <div v-if="!canQuery" class="query-disabled-tip">
        <el-icon><Lock /></el-icon>
        <span>请等待至少一个教务文件处理完成...</span>
      </div>
      <div class="input-area">
        <el-input
          v-model="question"
          placeholder="请输入您的问题..."
          clearable
          :disabled="!canQuery"
          @keyup.enter="handleSendQuestion"
        />
        <el-button type="primary" @click="handleSendQuestion" :loading="isQuerying" :disabled="!canQuery" style="margin-left: 10px;">
          发送
        </el-button>
      </div>
      <div v-if="answer" class="answer-box">
        <h4>智能助教的回答：</h4>
        <div class="markdown-body" data-color-mode="light" v-html="renderedAnswer"></div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue';
// ==================== START: 核心修改 3 ====================
// 导入 ElMessageBox 和 Delete 图标
import { ElMessage, ElPopconfirm, ElMessageBox } from 'element-plus';
import { Upload, Loading, WarningFilled, Lock, Delete } from '@element-plus/icons-vue';
// ==================== END: 核心修改 3 ====================
import { 
  uploadAcademicRecordsApi,
  getAcademicRecordsApi,
  deleteAcademicRecordApi,
  queryAcademicRecordsApi 
} from '@/api/student';
import type { AcademicRecordMetadataDTO } from '@/types/api';
import { marked } from 'marked';
import 'github-markdown-css/github-markdown.css';

const documents = ref<AcademicRecordMetadataDTO[]>([]);
const isUploading = ref(false);
const isLoadingList = ref(false);
const isQuerying = ref(false);
const question = ref('');
const answer = ref('');

// ==================== START: 核心修改 4 ====================
// --- 批量删除相关状态 ---
const selectedDocs = ref<AcademicRecordMetadataDTO[]>([]);
// ==================== END: 核心修改 4 ====================

let pollingTimer: number | null = null;

const canQuery = computed(() => documents.value.some(doc => doc.processingStatus === 'COMPLETED'));

const fetchDocuments = async () => {
  isLoadingList.value = true;
  try {
    const params = { page: 0, size: 100 };
    const response = await getAcademicRecordsApi(params);
    documents.value = response.content.map(doc => ({ ...doc, isDeleting: false }));
    const hasPending = documents.value.some(doc => isProcessing(doc.processingStatus));
    if (hasPending && !pollingTimer) {
        startPolling();
    } else if (!hasPending && pollingTimer) {
        stopPolling();
    }
  } catch (error) {
    console.error("Failed to fetch documents:", error);
  } finally {
    isLoadingList.value = false;
  }
};

const handleUpload = async (options: any) => {
  isUploading.value = true;
  try {
    await uploadAcademicRecordsApi(options.file);
    ElMessage.success('文件已接收，正在后台处理...');
    await fetchDocuments();
  } finally {
    isUploading.value = false;
  }
};

const handleDelete = async (docId: number) => {
  const docIndex = documents.value.findIndex(d => d.id === docId);
  if (docIndex === -1) return;

  const doc = documents.value[docIndex];
  doc.isDeleting = true;

  try {
    await deleteAcademicRecordApi(docId);
    documents.value.splice(docIndex, 1);
    ElMessage.success('文档删除成功');
  } catch(error) {
    console.error("Failed to delete document:", error);
    doc.isDeleting = false;
  }
};

// ==================== START: 核心修改 5 ====================
// --- 批量删除相关函数 ---
const handleSelectionChange = (selection: AcademicRecordMetadataDTO[]) => {
  selectedDocs.value = selection;
};

const handleBatchDelete = () => {
  if (selectedDocs.value.length === 0) {
    ElMessage.warning('请至少选择一个要删除的文件。');
    return;
  }
  
  ElMessageBox.confirm(
    `确定要批量删除选中的 ${selectedDocs.value.length} 个教务文件吗？此操作不可恢复。`,
    '警告',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    const idsToDelete = selectedDocs.value.map(doc => doc.id);
    isLoadingList.value = true; // 使用表格的 loading 状态提示用户
    try {
      // 循环调用单个删除接口
      // 注意：如果后端有批量删除接口，这里应该换成调用批量接口以提升性能
      for (const id of idsToDelete) {
        await deleteAcademicRecordApi(id);
      }
      ElMessage.success(`成功删除了 ${idsToDelete.length} 个文件。`);
      fetchDocuments(); // 重新加载数据
    } catch (error) {
      ElMessage.error('批量删除过程中发生错误。');
    } finally {
      isLoadingList.value = false;
    }
  }).catch(() => {
    // 用户点击取消，无需操作
  });
};
// ==================== END: 核心修改 5 ====================

const startPolling = () => {
    stopPolling();
    pollingTimer = window.setInterval(() => {
        fetchDocuments();
    }, 5000);
}

const stopPolling = () => {
    if (pollingTimer) {
        clearInterval(pollingTimer);
        pollingTimer = null;
    }
}

const handleSendQuestion = async () => {
  if (!question.value.trim()) {
    ElMessage.warning('请输入问题');
    return;
  }

  isQuerying.value = true;
  answer.value = '';

  try {
    const response = await queryAcademicRecordsApi({ question: question.value });
    answer.value = response.answer;
  } catch (error) {
    answer.value = "抱歉，查询出错了。请确保您已上传了相关教务文件，并等待系统处理完成。";
    console.error("Academic query failed:", error);
  } finally {
    isQuerying.value = false;
  }
};

const renderedAnswer = computed(() => {
    return answer.value ? marked.parse(answer.value) : '';
});

const isProcessing = (status: string) => status === 'PENDING' || status === 'PROCESSING';
const getStatusText = (status: string) => ({ PENDING: '待处理', PROCESSING: '处理中', COMPLETED: '已完成', FAILED: '处理失败' }[status] || '未知');
const getStatusTag = (status: string) => ({ PENDING: 'info', PROCESSING: 'primary', COMPLETED: 'success', FAILED: 'danger' }[status] || 'info');

onMounted(() => {
  fetchDocuments();
});

onUnmounted(() => {
  stopPolling();
});
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.input-area { display: flex; }
.answer-box { margin-top: 20px; }
.query-disabled-tip { color: #909399; margin-bottom: 15px; display: flex; align-items: center; gap: 8px; }
.markdown-body {
    box-sizing: border-box;
    padding: 20px;
    border: 1px solid #d0d7de;
    border-radius: 6px;
    background-color: #ffffff;
    text-align: left;
}
.markdown-body :deep(*) {
    color: #24292F !important;
}
</style>