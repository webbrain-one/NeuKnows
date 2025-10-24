<template>
  <el-tabs v-model="activeTab" type="border-card">
    <el-tab-pane label="公共知识库管理" name="knowledgeBase">
      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <span>公共知识库文档列表</span>
            <div>
              <!-- 批量删除按钮，仅在有选中项时显示 -->
              <el-button
                v-if="selectedPublicDocs.length > 0"
                type="danger"
                :icon="Delete"
                @click="handleBatchDeletePublicDocs"
                style="margin-right: 12px;"
              >
                批量删除 ({{ selectedPublicDocs.length }})
              </el-button>

              <!-- 上传按钮 -->
              <el-upload
                :show-file-list="false"
                :http-request="() => {}"
                :before-upload="beforeUpload"
              >
                <el-button type="primary" :loading="isKbUploading">
                  <el-icon><UploadFilled /></el-icon> 上传新公共文档
                </el-button>
              </el-upload>
            </div>
          </div>
        </template>

        <!-- 上传中文件列表 (保持不变) -->
        <div v-if="tempUploadingFiles.length > 0" class="upload-progress-section">
          <!-- ... -->
        </div>

        <!-- 表格部分 -->
        <el-table :data="publicDocs" v-loading="isKbLoading" @selection-change="handlePublicDocSelectionChange">
          <el-table-column type="selection" width="55" />
          <el-table-column prop="fileName" label="文件名" />

                    <!-- ==================== START: 核心修改 1.1 ==================== -->
          <!-- 新增一列来显示 sourceType -->
          <el-table-column prop="sourceType" label="来源类型" width="120">
            <template #default="{ row }">
              <el-tag :type="row.sourceType === 'OFFICIAL' ? 'success' : 'info'">
                {{ row.sourceType === 'OFFICIAL' ? '官方' : '非官方' }}
              </el-tag>
            </template>
          </el-table-column>
          <!-- ==================== END: 核心修改 1.1 ==================== -->


          <el-table-column prop="topic" label="主题/分类" />
          <el-table-column prop="processingStatus" label="状态">
            <template #default="{ row }">
              <el-tag :type="getStatusTag(row.processingStatus)">{{ getStatusText(row.processingStatus) }}</el-tag>
              <el-icon v-if="isProcessing(row.processingStatus)" class="is-loading" style="margin-left: 5px;"><Loading /></el-icon>
              <el-tooltip v-if="row.processingStatus === 'FAILED'" :content="row.errorMessage" placement="top">
                <el-icon style="margin-left: 5px; cursor: pointer;"><WarningFilled /></el-icon>
              </el-tooltip>
            </template>
          </el-table-column>
          <el-table-column label="操作">
            <template #default="{ row }">
              <el-popconfirm title="确定删除这个公共文档吗？" @confirm="handleDeletePublicDoc(row.id)">
                <template #reference><el-button type="danger" size="small">删除</el-button></template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-tab-pane>

    <el-tab-pane label="身份认证名单管理" name="verificationData">
      <el-card shadow="never">
        <template #header>上传认证依据文件 (CSV)</template>
        <el-upload
          drag
          action="#"
          :http-request="handleUploadVerificationFile"
          :limit="1"
        >
          <el-icon class="el-icon--upload"><upload-filled /></el-icon>
          <div class="el-upload__text">
            拖拽CSV文件到此处或 <em>点击上传</em>
          </div>
        </el-upload>
      </el-card>
    </el-tab-pane>
  </el-tabs>

  <!-- 上传元数据填写弹窗 -->
  <el-dialog v-model="uploadDialogVisible" title="填写文档元数据" width="500px" :close-on-click-modal="false" @closed="resetUploadForm">
    <el-form :model="uploadForm" :rules="uploadRules" ref="uploadFormRef" label-width="100px">
      <el-form-item label="待上传文件">
        <span style="color: #606266;">{{ uploadForm.file?.name }}</span>
      </el-form-item>
      <el-form-item label="来源名称" prop="sourceName">
        <el-input v-model="uploadForm.sourceName" placeholder="例如：2024年本科招生简章"></el-input>
      </el-form-item>
      <el-form-item label="主题/分类" prop="topic">
        <el-input v-model="uploadForm.topic" placeholder="例如：招生政策"></el-input>
      </el-form-item>
            <!-- ==================== START: 核心修改 1.2 ==================== -->
      <!-- 新增：来源类型选择框 -->
      <el-form-item label="来源类型" prop="sourceType">
        <el-radio-group v-model="uploadForm.sourceType">
          <el-radio label="OFFICIAL">官方</el-radio>
          <el-radio label="UNOFFICIAL">非官方</el-radio>
        </el-radio-group>
      </el-form-item>
      <!-- ==================== END: 核心修改 1.2 ==================== -->




    </el-form>
    <template #footer>
      <el-button @click="uploadDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleConfirmUpload" :loading="isConfirmingUpload">确认上传</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, watch } from 'vue';
import { ElMessage, ElPopconfirm, ElMessageBox } from 'element-plus';
import { UploadFilled, Document, Loading, WarningFilled, Delete } from '@element-plus/icons-vue';
import { 
  getPublicDocumentsApi, 
  uploadPublicDocumentApi, 
  deletePublicDocumentApi,
  uploadVerificationDataApi 
} from '@/api/admin';

const activeTab = ref('knowledgeBase');
const publicDocs = ref([]);
const isKbLoading = ref(false);
const isKbUploading = ref(false);
const tempUploadingFiles = ref([]);
let pollingTimer = null;

// --- 上传弹窗相关状态 ---
const uploadDialogVisible = ref(false);
const uploadFormRef = ref(null);
const uploadForm = reactive({
  file: null,
  sourceName: '',
  topic: '',
  sourceType: 'OFFICIAL', // 新增字段，并默认为“官方”
});
const isConfirmingUpload = ref(false);
const uploadRules = {
  sourceName: [{ required: true, message: '请输入来源名称', trigger: 'blur' }],
  topic: [{ required: true, message: '请输入主题或分类', trigger: 'blur' }],
  sourceType: [{ required: true, message: '请选择来源类型', trigger: 'change' }], // 新增校验规则
};
// --- 新增重置表单的函数 ---
const resetUploadForm = () => {
    uploadFormRef.value?.resetFields();
    uploadForm.file = null;
    uploadForm.sourceType = 'OFFICIAL'; // 确保关闭后重置为默认值
};
// --- 批量删除相关状态 ---
const selectedPublicDocs = ref([]);

const fetchPublicDocs = async () => {
    isKbLoading.value = true;
    try {
        const response = await getPublicDocumentsApi({ page: 0, size: 100 });
        if (response && response.content) {
            publicDocs.value = response.content;
            const hasPending = publicDocs.value.some(doc => isProcessing(doc.processingStatus));
            if (hasPending && !pollingTimer) {
              startPolling();
            } else if (!hasPending && pollingTimer) {
              stopPolling();
            }
        } else {
            publicDocs.value = [];
        }
    } catch (error) {
        console.error("Failed to fetch public documents:", error);
        publicDocs.value = []; 
    } finally {
        isKbLoading.value = false;
    }
};

const beforeUpload = (rawFile) => {
  const allowedTypes = [
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document', // .docx
    'application/msword', // .doc
    'application/pdf',
    'text/plain'
  ];
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('上传文件只能是 PDF, DOC, DOCX, 或 TXT 格式!');
    return false;
  }
  
  uploadForm.file = rawFile;
  // 智能地移除文件扩展名作为默认的 sourceName
  uploadForm.sourceName = rawFile.name.replace(/\.[^/.]+$/, "");
  uploadForm.topic = '';
  uploadDialogVisible.value = true;
  
  return false; // 阻止自动上传
};



// ==================== START: 核心修改 1.4 ====================
// --- 修改确认上传的函数 ---
const handleConfirmUpload = async () => {
  if (!uploadFormRef.value) return;
  await uploadFormRef.value.validate(async (valid) => {
    if (valid) {
      isConfirmingUpload.value = true;
      isKbUploading.value = true;
      
      try {
        // 将 uploadForm 中的所有数据传递给 API
        await uploadPublicDocumentApi({
          file: uploadForm.file,
          sourceName: uploadForm.sourceName,
          topic: uploadForm.topic,
          sourceType: uploadForm.sourceType, // 传递新的字段
        });

        ElMessage.success('文件已提交给后端，正在等待处理...');
        uploadDialogVisible.value = false;
        fetchPublicDocs();
        if (!pollingTimer) startPolling();

      } catch (error) {
        // 错误已由 axios 拦截器处理
      } finally {
        isConfirmingUpload.value = false;
        isKbUploading.value = false;
      }
    }
  });
};
// ==================== END: 核心修改 1.4 ====================

const handleDeletePublicDoc = async (docId) => {
    try {
        await deletePublicDocumentApi(docId);
        ElMessage.success('文档已删除');
        fetchPublicDocs();
    } catch(error) {
        // 错误已由 axios 拦截器处理
    }
};

const handlePublicDocSelectionChange = (selection) => {
  selectedPublicDocs.value = selection;
};

const handleBatchDeletePublicDocs = () => {
  if (selectedPublicDocs.value.length === 0) {
    ElMessage.warning('请至少选择一个要删除的文档。');
    return;
  }
  
  ElMessageBox.confirm(
    `确定要批量删除选中的 ${selectedPublicDocs.value.length} 个公共文档吗？此操作不可恢复。`,
    '警告',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    const idsToDelete = selectedPublicDocs.value.map(doc => doc.id);
    isKbLoading.value = true;
    try {
      for (const id of idsToDelete) {
        await deletePublicDocumentApi(id);
      }
      ElMessage.success(`成功删除了 ${idsToDelete.length} 个文档。`);
      fetchPublicDocs();
    } catch (error) {
      // 错误已由 axios 拦截器处理
    } finally {
      isKbLoading.value = false;
    }
  }).catch(() => {});
};

const handleUploadVerificationFile = async (options) => {
    const isCsv = options.file.type === 'text/csv' || options.file.name.endsWith('.csv');
    if (!isCsv) {
        ElMessage.error('请上传 CSV 格式的文件！');
        return;
    }
    try {
        await uploadVerificationDataApi(options.file);
        ElMessage.success('身份认证名单上传成功！');
    } catch(error) {
        // 错误已由 axios 拦截器处理
    }
};

const startPolling = () => {
    stopPolling();
    pollingTimer = window.setInterval(fetchPublicDocs, 5000);
};

const stopPolling = () => {
    if (pollingTimer) {
        clearInterval(pollingTimer);
        pollingTimer = null;
    }
};

const isProcessing = (status) => status === 'PENDING' || status === 'PROCESSING';
const getStatusText = (status) => ({ PENDING: '待处理', PROCESSING: '处理中', COMPLETED: '已完成', FAILED: '处理失败' }[status] || '未知');
const getStatusTag = (status) => ({ PENDING: 'info', PROCESSING: 'primary', COMPLETED: 'success', FAILED: 'danger' }[status] || 'info');


onMounted(() => {
    if(activeTab.value === 'knowledgeBase') {
        fetchPublicDocs();
    }
});

watch(activeTab, (newTab) => {
    if (newTab === 'knowledgeBase') {
        fetchPublicDocs();
    } else {
        stopPolling();
    }
});

onUnmounted(() => {
    stopPolling();
});
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.tab-card {
  border: none;
  box-shadow: none;
}
.upload-progress-section { 
  margin-top: 20px; 
}
.uploading-item { 
  display: flex; 
  align-items: center; 
  padding: 8px 0; 
  font-size: 14px; 
}
.uploading-item .el-icon { 
  margin-right: 8px; 
}
</style>