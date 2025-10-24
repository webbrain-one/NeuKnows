<template>
  <el-card>
    <template #header>拍照搜题 / 问答</template>
    
    <!-- 图像上传区域 (保持不变) -->
    <el-upload
      class="image-uploader"
      drag
      action="#"
      :show-file-list="false"
      :before-upload="handleBeforeUpload"
      :http-request="() => {}"
      :disabled="!!route.params.sessionId"
    >
      <div v-if="imageUrl" class="image-preview-container">
        <img :src="imageUrl" class="image-preview" alt="题目图片预览" />
        <el-button 
          class="reselect-btn"
          type="danger" 
          :icon="CircleClose" 
          @click.stop="clearImage" 
          circle 
          title="清除当前图片并重新开始"
        />
      </div>
      <div v-else>
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          拖拽题目图片到此处或 <em>点击上传</em>
        </div>
      </div>
       <template #tip>
          <div class="el-upload__tip" v-if="!!route.params.sessionId">
            当前为历史记录查看模式，如需搜新题请点击图片右上角的关闭按钮。
          </div>
        </template>
    </el-upload>

    <!-- 补充问题 & 提交区域 (保持不变) -->
    <div class="query-section">
       <el-input
        v-model="imageAccompanyText"
        placeholder="请先上传图片，然后在此补充您的问题（可选）"
        size="large"
        clearable
        :disabled="!imageUrl"
        @keyup.enter="startAnalysis"
      />
      <el-button 
        type="primary" 
        size="large" 
        @click="startAnalysis"
        :disabled="!imageUrl"
        :loading="isLoading"
        style="margin-left: 10px;"
      >
        <el-icon style="margin-right: 5px;"><Search /></el-icon>
        {{ route.params.sessionId ? '基于当前内容追问' : '开始分析' }}
      </el-button>
    </div>

    <el-divider v-if="result || isLoading" />
    <div v-if="isLoading" class="result-box" v-loading="true" :element-loading-text="loadingText"></div>
    
    <!-- 结果渲染区域 (v-html 和 ref 保持不变) -->
    <div 
      v-if="result" 
      class="result-box markdown-body" 
      data-color-mode="light" 
      ref="resultBoxRef" 
      v-html="renderedAnswer"
    >
    </div>
  </el-card>
</template>

<script setup>
// ==================== START: 核心修改区域 1 ====================
// 移除 inject，因为我们将直接使用 window.MathJax
import { ref, computed, onMounted, watch, nextTick } from 'vue';
// ==================== END: 核心修改区域 1 ====================

import { useRoute, useRouter } from 'vue-router';
import { UploadFilled, Search, CircleClose } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import { photoQueryApi } from '@/api/student'; 
import { getSessionDetailApi } from '@/api/common';
import { marked } from 'marked';
import 'github-markdown-css/github-markdown.css';

const route = useRoute();
const router = useRouter();

const isLoading = ref(false);
const loadingText = ref('');
const result = ref(null);
const imageUrl = ref('');
const imageFile = ref(null);
const imageAccompanyText = ref('');

const resultBoxRef = ref(null);

// ==================== START: 核心修改区域 2 ====================
// renderMixedContent 函数和 renderedAnswer 计算属性保持不变，它们是正确的。
const renderMixedContent = (text) => {
  if (!text) return '';
  const latexParts = [];
  const placeholderPrefix = '<!-- LATEX_PLACEHOLDER_';
  const placeholderSuffix = ' -->';
  let processedText = text.replace(/\$\$(.*?)\$\$|\$(.*?)\$/gs, (match) => {
    latexParts.push(match);
    return `${placeholderPrefix}${latexParts.length - 1}${placeholderSuffix}`;
  });
  let html = marked.parse(processedText);
  html = html.replace(new RegExp(`${placeholderPrefix}(\\d+)${placeholderSuffix}`, 'g'), (match, index) => {
    return latexParts[parseInt(index, 10)];
  });
  return html;
};

const renderedAnswer = computed(() => {
  return renderMixedContent(result.value?.answer);
});

// watch 监听器是关键，修改它以直接使用 window.MathJax
watch(result, async (newResult) => {
  if (newResult && newResult.answer) {
    await nextTick();
    // 直接检查 window.MathJax 是否存在，以及 DOM 元素是否已准备好
    if (window.MathJax && resultBoxRef.value) {
      try {
        // 调用 MathJax 的 typesetPromise 方法，这是推荐的异步调用方式
        await window.MathJax.typesetPromise([resultBoxRef.value]);
      } catch (e) {
        console.error('MathJax typesetting failed:', e);
      }
    }
  }
});
// ==================== END: 核心修改区域 2 ====================


onMounted(() => {
  const sessionId = route.params.sessionId;
  if (sessionId) {
    loadHistory(sessionId);
  }
});

const loadHistory = async (sessionId) => {
  isLoading.value = true;
  loadingText.value = '正在加载历史记录...';
  try {
    const detail = await getSessionDetailApi(sessionId);
    const messages = detail.messages || [];
    
    const userMessage = messages.find(m => m.type === 'user');
    if (userMessage) {
      if (userMessage.imageUrl) {
        imageUrl.value = userMessage.imageUrl;
      }
      imageAccompanyText.value = userMessage.content || '';
    }
    
    const aiMessage = messages.find(m => m.type === 'ai');
    if (aiMessage) {
      result.value = { answer: aiMessage.content, sessionId: detail.sessionId };
    }
    
    ElMessage.success('历史记录加载成功！');
  } catch (error) {
    ElMessage.error('加载历史记录失败！');
    console.error('Failed to load photo search history:', error);
  } finally {
    isLoading.value = false;
  }
};

const handleBeforeUpload = (rawFile) => {
  const isImage = rawFile.type.startsWith('image/');
  if (!isImage) {
    ElMessage.error('只能上传图片文件！');
    return false;
  }
  clearImage(false);
  imageUrl.value = URL.createObjectURL(rawFile);
  imageFile.value = rawFile;
  return false;
};

const clearImage = (doRoute = true) => {
  if (imageUrl.value && imageUrl.value.startsWith('blob:')) {
    URL.revokeObjectURL(imageUrl.value);
  }
  imageUrl.value = '';
  imageFile.value = null;
  imageAccompanyText.value = '';
  result.value = null;
  if (doRoute && route.params.sessionId) {
    router.replace({ name: 'StudentPhotoSearch' });
  }
};

const startAnalysis = async () => {
    if (!imageUrl.value) {
        ElMessage.warning('请先上传一张图片！');
        return;
    }
    isLoading.value = true;
    loadingText.value = '正在进行图文分析...';
    try {
        const response = await photoQueryApi({
            image: imageFile.value, 
            question: imageAccompanyText.value,
            sessionId: route.params.sessionId,
        });
        result.value = response;
        if (response.sessionId && !route.params.sessionId) {
            router.push({ name: 'StudentPhotoSearch', params: { sessionId: response.sessionId } });
        }
    } catch (error) {
        console.error('Photo search analysis failed:', error);
    } finally {
        isLoading.value = false;
    }
};

</script>

<style scoped>
/* 样式保持不变 */
.image-uploader {
  :deep(.el-upload-dragger) { padding: 0; border-radius: 8px; transition: border-color 0.3s; min-height: 250px; display: flex; justify-content: center; align-items: center; position: relative; }
  :deep(.el-upload__tip) { position: absolute; bottom: 10px; left: 50%; transform: translateX(-50%); color: #909399; }
}
.image-preview-container { position: relative; width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; padding: 20px; box-sizing: border-box; }
.image-preview { max-width: 100%; max-height: 400px; object-fit: contain; border-radius: 6px; }
.reselect-btn { position: absolute; top: 15px; right: 15px; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1); }
.query-section { display: flex; align-items: center; margin-top: 20px; }
.query-section .el-input.is-disabled :deep(.el-input__wrapper) { background-color: #f5f7fa; cursor: not-allowed; }
.result-box { margin-top: 20px; min-height: 100px; }
.markdown-body { box-sizing: border-box; width: 100%; padding: 20px; border: 1px solid #d0d7de; border-radius: 6px; background-color: #ffffff; text-align: left; line-height: 1.7; }
.markdown-body :deep(h1), .markdown-body :deep(h2), .markdown-body :deep(h3), .markdown-body :deep(h4), .markdown-body :deep(h5), .markdown-body :deep(h6) { color: #1f2328 !important; border-bottom-color: #d0d7de !important; }
.markdown-body :deep(p), .markdown-body :deep(li), .markdown-body :deep(td), .markdown-body :deep(th) { color: #24292e !important; }
.markdown-body :deep(a) { color: #0969da !important; }
.markdown-body :deep(code) { color: #24292e !important; background-color: rgba(175, 184, 193, 0.2) !important; }
.markdown-body :deep(pre) { background-color: #f6f8fa !important; }
.markdown-body :deep(pre code) { color: #24292e !important; background-color: transparent !important; }
</style>