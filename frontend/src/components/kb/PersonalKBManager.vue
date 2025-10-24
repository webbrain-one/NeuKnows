<template>
  <div>

    <div class="actions">
      <!-- 批量删除按钮 -->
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
        :before-upload="beforeUpload"
      >
        <el-button type="primary" :loading="isUploading">
          <el-icon style="margin-right: 8px;"><UploadFilled /></el-icon>
          上传新文档
        </el-button>
      </el-upload>
    </div>




    <!-- <div class="actions">
      <el-upload
        :show-file-list="false"
        :http-request="handleUpload"
        :before-upload="beforeUpload"
      >
        <el-button type="primary" :loading="isUploading">
          <el-icon style="margin-right: 8px;"><UploadFilled /></el-icon>
          上传新文档
        </el-button>
      </el-upload>
    </div> -->
    
    <div v-if="uploadingFiles.length > 0" class="upload-progress-section">
      <el-divider />
      <h4>正在上传</h4>
      <div v-for="file in uploadingFiles" :key="file.uid" class="uploading-item">
        <span><el-icon><Document /></el-icon> {{ file.name }}</span>
        <el-progress :percentage="100" status="success" :indeterminate="true" :duration="2" style="width: 200px; margin: 0 15px;" />
        <span>上传中...</span>
      </div>
    </div>

    <el-divider />





    <div class="document-list">
      <h3>已上传文档列表</h3>
      <!-- 添加 @selection-change 事件 -->
      <el-table :data="documents" v-loading="isLoadingDocs" @selection-change="handleSelectionChange" empty-text="您还没有上传任何文档">
        <!-- 添加多选列 -->
        <el-table-column type="selection" width="55" />
        <el-table-column prop="fileName" label="文件名" />
        <el-table-column prop="processingStatus" label="处理状态">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.processingStatus)">{{ getStatusText(row.processingStatus) }}<el-icon v-if="isProcessing(row.processingStatus)" class="is-loading" style="margin-left: 5px;"><Loading /></el-icon></el-tag>
            <el-tooltip v-if="row.processingStatus === 'FAILED'" :content="row.errorMessage" placement="top"><el-icon style="margin-left: 5px; cursor: pointer;"><WarningFilled /></el-icon></el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="上传时间" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-popconfirm title="确定要删除这个文档吗？" @confirm="handleDelete(row.id)"><template #reference><el-button type="danger" size="small" :loading="row.isDeleting">删除</el-button></template></el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-if="docPagination.total > 0" layout="total, sizes, prev, pager, next" :total="docPagination.total" v-model:current-page="docPagination.current" v-model:page-size="docPagination.size" @size-change="fetchDocuments" @current-change="fetchDocuments" style="margin-top: 20px; justify-content: flex-end;" />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue';
import { ElMessage, ElPopconfirm } from 'element-plus';
import { UploadFilled, Document, Loading, WarningFilled } from '@element-plus/icons-vue';
import { uploadPersonalDocumentApi, getPersonalDocumentsApi, deletePersonalDocumentApi } from '@/api/common';


const selectedDocs = ref([]);
const handleSelectionChange = (selection) => {
  selectedDocs.value = selection;
};

const handleBatchDelete = () => {
  if (selectedDocs.value.length === 0) return;
  ElMessageBox.confirm(
    `确定要批量删除选中的 ${selectedDocs.value.length} 个个人文档吗？`, '警告',
    { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    const idsToDelete = selectedDocs.value.map(doc => doc.id);
    isLoadingDocs.value = true;
    try {
      for (const id of idsToDelete) {
        await deletePersonalDocumentApi(id);
      }
      ElMessage.success(`成功删除了 ${idsToDelete.length} 个文档。`);
      fetchDocuments();
    } catch (error) {
      ElMessage.error('批量删除失败。');
    } finally {
      isLoadingDocs.value = false;
    }
  }).catch(() => {});
};


const documents = ref([]);
const isLoadingDocs = ref(false);
const isUploading = ref(false);
const uploadingFiles = ref([]);
const docPagination = reactive({ current: 1, size: 10, total: 0 });
let pollingTimer = null;

const fetchDocuments = async () => { isLoadingDocs.value = true; try { const params = { page: docPagination.current - 1, size: docPagination.size, sort: 'createdAt,desc' }; const response = await getPersonalDocumentsApi(params); documents.value = response.content.map(doc => ({ ...doc, isDeleting: false })); docPagination.total = response.totalElements; const hasPending = documents.value.some(doc => isProcessing(doc.processingStatus)); if (hasPending && !pollingTimer) startPolling(); else if (!hasPending && pollingTimer) stopPolling(); } finally { isLoadingDocs.value = false; } };
const beforeUpload = (rawFile) => { const types = ['application/vnd.openxmlformats-officedocument.wordprocessingml.document', 'application/pdf', 'text/plain']; if (!types.includes(rawFile.type)) { ElMessage.error('上传文件只能是 PDF, DOCX, 或 TXT 格式!'); return false; } uploadingFiles.value.push({ uid: rawFile.uid, name: rawFile.name }); return true; };
const handleUpload = async (options) => { const fileToUpload = options.file; isUploading.value = true; try { const response = await uploadPersonalDocumentApi(fileToUpload); fetchDocuments(); } finally { uploadingFiles.value = uploadingFiles.value.filter(f => f.uid !== fileToUpload.uid); isUploading.value = false; } };
const handleDelete = async (docId) => { const docIndex = documents.value.findIndex(d => d.id === docId); if (docIndex === -1) return; const doc = documents.value[docIndex]; doc.isDeleting = true; try { await deletePersonalDocumentApi(docId); documents.value.splice(docIndex, 1); ElMessage.success('文档删除成功'); } catch(error) { doc.isDeleting = false; } };
const startPolling = () => { stopPolling(); pollingTimer = window.setInterval(fetchDocuments, 5000); };
const stopPolling = () => { if (pollingTimer) { clearInterval(pollingTimer); pollingTimer = null; } };
const isProcessing = (status) => status === 'PENDING' || status === 'PROCESSING';
const getStatusText = (status) => ({ PENDING: '待处理', PROCESSING: '处理中', COMPLETED: '已完成', FAILED: '处理失败' }[status] || '未知');
const getStatusTag = (status) => ({ PENDING: 'info', PROCESSING: 'primary', COMPLETED: 'success', FAILED: 'danger' }[status] || 'info');

onMounted(() => { fetchDocuments(); });
onUnmounted(() => { stopPolling(); });
</script>

<style scoped>
.actions { margin-bottom: 20px; }
.upload-progress-section { margin-top: 20px; }
.uploading-item { display: flex; align-items: center; padding: 8px 0; font-size: 14px; }
.uploading-item .el-icon { margin-right: 8px; }
</style>