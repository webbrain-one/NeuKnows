<template>
  <el-row :gutter="20">
    <el-col :span="12">
      <el-card>
        <template #header>1. 上传简历 & JD</template>
        <el-form label-position="top">
          <el-form-item label="上传简历文件 (PDF/DOCX) 或填写文本">
            <el-upload action="#" :limit="1" :http-request="handleResumeUpload" :disabled="!!route.params.sessionId">
              <el-button type="primary" :disabled="!!route.params.sessionId">选择简历文件</el-button>
            </el-upload>
            <el-input 
              v-model="resumeText" 
              type="textarea" 
              :rows="10" 
              placeholder="或者在此处粘贴简历文本" 
              style="margin-top: 10px;"
              :disabled="!!route.params.sessionId"
            ></el-input>
            <p v-if="!!route.params.sessionId" class="history-mode-tip">历史记录模式下，无法修改简历。</p>
          </el-form-item>
          <el-form-item label="目标岗位描述 (Job Description)">
             <el-input v-model="jobDescription" type="textarea" :rows="10" placeholder="填写您想申请的岗位的JD"></el-input>
          </el-form-item>
          <el-form-item>
            <el-button type="success" @click="startAnalysis" :loading="isLoading">
              {{ route.params.sessionId ? '基于当前内容重新分析' : '开始分析' }}
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </el-col>
    <el-col :span="12">
      <el-card>
        <template #header>2. 分析报告</template>
        <div v-if="isLoading" v-loading="true" element-loading-text="AI 正在为您分析简历和JD匹配度..." style="min-height: 400px;"></div>
        <div v-else-if="!analysisResult">暂无分析报告，请在左侧提交简历和JD</div>
        <div v-else>
          <el-descriptions title="匹配度概览" :column="1" border>
            <el-descriptions-item label="岗位匹配度">
              <el-progress :percentage="analysisResult.matchScore" :color="scoreColor" />
            </el-descriptions-item>
            <el-descriptions-item label="核心总结">{{ analysisResult.summary }}</el-descriptions-item>
          </el-descriptions>
          <!-- 这里可以继续展示 strengths, weaknesses, detailedSuggestions 等 -->
          <h4 style="margin-top: 20px;">优势</h4>
          <ul v-if="analysisResult.strengths && analysisResult.strengths.length">
            <li v-for="(strength, index) in analysisResult.strengths" :key="'s'+index">
              <strong>{{ strength.area }}:</strong> {{ strength.analysis }}
            </li>
          </ul>
          <p v-else>暂无优势分析。</p>

          <h4 style="margin-top: 20px;">待改进点</h4>
          <ul v-if="analysisResult.weaknesses && analysisResult.weaknesses.length">
            <li v-for="(weakness, index) in analysisResult.weaknesses" :key="'w'+index">
              <strong>{{ weakness.area }}:</strong> {{ weakness.analysis }}
            </li>
          </ul>
          <p v-else>暂无待改进点分析。</p>

          <h4 style="margin-top: 20px;">详细建议</h4>
          <div v-if="analysisResult.detailedSuggestions && analysisResult.detailedSuggestions.length">
            <div v-for="(suggestion, index) in analysisResult.detailedSuggestions" :key="'ds'+index" style="margin-bottom: 15px;">
              <h5>{{ suggestion.sectionToImprove }}</h5>
              <p><strong>建议:</strong> {{ suggestion.suggestion }}</p>
              <p><strong>改进前示例:</strong> {{ suggestion.exampleBefore }}</p>
              <p><strong>改进后示例:</strong> {{ suggestion.exampleAfter }}</p>
            </div>
          </div>
          <p v-else>暂无详细建议。</p>

        </div>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { analyzeResumeApi } from '@/api/student';
import { useRoute, useRouter } from 'vue-router';
import { getSessionDetailApi } from '@/api/common';
import type { ResumeAnalysisResponseDTO } from '@/types/api';

const router = useRouter(); 
const route = useRoute();

const resumeFile = ref<File | null>(null);
const resumeText = ref('');
const jobDescription = ref('');
const isLoading = ref(false);
const analysisResult = ref<ResumeAnalysisResponseDTO | null>(null);

/**
 * onMounted Hook: 组件加载时检查路由参数
 */
onMounted(() => {
  const sessionId = route.params.sessionId as string;
  if (sessionId) {
    loadHistory(sessionId);
  }
});

/**
 * 加载历史分析记录
 * @param sessionId - 会话ID
 */
const loadHistory = async (sessionId: string) => {
  isLoading.value = true;
  analysisResult.value = null;
  try {
    const detail = await getSessionDetailApi(sessionId);
    const messages = detail.messages || [];

    // 假设AI的回答中存储了完整的分析报告 (JSON字符串)
    const aiMessage = messages.find(m => m.type === 'ai');
    if (aiMessage && aiMessage.content) {
      // 解析JSON字符串来恢复分析结果对象
      analysisResult.value = JSON.parse(aiMessage.content);
    }
    
    // 假设用户的输入中存储了当时的JD
    const userMessage = messages.find(m => m.type === 'user');
    if (userMessage && userMessage.content) {
        // 从历史记录中恢复JD到输入框
        jobDescription.value = userMessage.content;
    }

    ElMessage.success('历史分析报告加载成功！');
  } catch (error) {
    ElMessage.error('加载历史分析报告失败！请检查控制台获取更多信息。');
    console.error('Failed to load resume analysis history:', error);
  } finally {
    isLoading.value = false;
  }
};

/**
 * 处理简历文件上传
 */
const handleResumeUpload = (options: any) => {
  resumeFile.value = options.file;
  ElMessage.success('简历文件已选择');
  // 在Element Plus的http-request中，返回一个resolve的Promise即可
  return Promise.resolve();
};

/**
 * 开始或重新开始分析
 */
const startAnalysis = async () => {
  // 在非历史模式下，检查简历和JD是否都已提供
  if (!route.params.sessionId && !resumeFile.value && !resumeText.value) {
    ElMessage.warning('请上传或粘贴您的简历内容。');
    return;
  }
  if (!jobDescription.value.trim()) {
    ElMessage.warning('请填写目标岗位的JD（Job Description）。');
    return;
  }

  isLoading.value = true;
  analysisResult.value = null;

  try {
    const response = await analyzeResumeApi({
      resumeFile: resumeFile.value,
      resumeText: resumeText.value,
      jobDescription: jobDescription.value,
      // 如果是历史模式下的重新分析，带上sessionId
      sessionId: route.params.sessionId as string | undefined,
    });

    analysisResult.value = response;
    ElMessage.success('简历分析完成！');

    // // 如果是首次分析，后端会返回一个新的sessionId，此时可以跳转
    // if (response.sessionId && !route.params.sessionId) {
    //   ElMessage.info('分析结果已保存到个人知识库，即将跳转。');
    //   setTimeout(() => {
    //     router.push(`/user/knowledge?sessionId=${response.sessionId}`); 
    //   }, 1500); 
    // }


    
    // ==================== START: 核心修改 ====================
    // 2. 如果是首次分析（URL中没有sessionId），则用API返回的新sessionId更新URL
    //    我们使用 router.replace，这样用户点击浏览器后退时不会回到无sessionId的状态
    if (response.sessionId && !route.params.sessionId) {
      ElMessage.info('分析结果已自动保存到您的历史会话中。');
      router.replace({ name: 'StudentResumeAnalyzer', params: { sessionId: response.sessionId } });
    }
    // ==================== END: 核心修改 ====================

  } catch (error) {
    console.error('Resume analysis failed:', error);
    // 错误信息已由axios拦截器统一处理，这里不再重复提示
  }
  finally {
    isLoading.value = false;
  }
};

/**
 * 根据匹配分数计算进度条颜色
 */
const scoreColor = computed(() => {
    const score = analysisResult.value?.matchScore || 0;
    if (score >= 80) return '#67c23a'; // 优秀 (绿色)
    if (score >= 60) return '#e6a23c'; // 良好 (橙色)
    return '#f56c6c'; // 有待提高 (红色)
});

</script>

<style scoped>
.history-mode-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
}
</style>