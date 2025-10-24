<template>
  <el-tabs v-model="activeTab" type="border-card">
    <!-- ==================== 智能生成教学大纲 ==================== -->
    <el-tab-pane label="智能生成教学大纲" name="syllabus">
      <el-card shadow="never" class="tab-card">
        <template #header>填写大纲生成条件</template>
        <el-form :model="syllabusForm" :rules="syllabusRules" ref="syllabusFormRef" label-width="140px" style="max-width: 800px;">
          <el-form-item label="课程名称" prop="courseName">
            <el-input v-model="syllabusForm.courseName" placeholder="例如：现代操作系统原理"></el-input>
          </el-form-item>
          <el-form-item label="总课时" prop="courseHours">
            <el-input-number v-model="syllabusForm.courseHours" :min="1" :step="4" />
          </el-form-item>
          <el-form-item label="授课对象" prop="targetAudience">
            <el-input v-model="syllabusForm.targetAudience" placeholder="例如：计算机科学与技术专业大三学生"></el-input>
          </el-form-item>
          <el-form-item label="核心主题 (每行一个)" prop="keyTopics">
            <el-input v-model="keyTopicsInput" type="textarea" :rows="5" placeholder="进程与线程管理
内存管理与虚拟内存
文件系统" @input="updateKeyTopics" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="generateSyllabus" :loading="isProcessingSyllabus">生成大纲</el-button>
            <el-button @click="resetSyllabusForm">重置表单</el-button>
          </el-form-item>
        </el-form>

        <el-divider v-if="generatedSyllabus || isProcessingSyllabus" />
        <div v-if="isProcessingSyllabus" v-loading="true" element-loading-text="AI 正在奋笔疾书，请耐心等待..." style="min-height: 200px;"></div>
        <div v-if="generatedSyllabus" class="result-container">
          <h3>生成结果预览</h3>
          <el-descriptions title="课程概览" :column="1" border style="margin-bottom: 20px;">
            <el-descriptions-item label="课程名称">{{ generatedSyllabus.courseName }}</el-descriptions-item>
            <el-descriptions-item label="总课时">{{ generatedSyllabus.totalHours }} 学时</el-descriptions-item>
            <!-- 模板中这一行报错，因为它调用的 renderMarkdown 函数未定义 -->
            <el-descriptions-item label="课程描述" v-if="generatedSyllabus.courseDescription">
              <div class="markdown-content" v-html="renderMarkdown(generatedSyllabus.courseDescription)"></div>
            </el-descriptions-item>
          </el-descriptions>

          <h4 v-if="generatedSyllabus.weeklySchedule && generatedSyllabus.weeklySchedule.length">教学周程安排</h4>
          <el-collapse v-if="generatedSyllabus.weeklySchedule && generatedSyllabus.weeklySchedule.length" accordion>
            <el-collapse-item v-for="week in generatedSyllabus.weeklySchedule" :key="week.weekNumber" :title="`第 ${week.weekNumber} 周: ${week.topicTitle}`">
              <p><strong>学习目标:</strong></p>
              <ul>
                <li v-for="(obj, objIndex) in week.learningObjectives" :key="objIndex">{{ obj }}</li>
              </ul>
              <p><strong>作业安排:</strong> {{ week.assignments || '无' }}</p>
            </el-collapse-item>
          </el-collapse>
        </div>
      </el-card>
    </el-tab-pane>

    <!-- ==================== 智能生成试题 ==================== -->
    <el-tab-pane label="智能生成试题" name="questions">
      <el-card shadow="never" class="tab-card">
        <template #header>填写试题生成条件</template>
        <el-form :model="questionForm" :rules="questionRules" ref="questionFormRef" label-width="120px" style="max-width: 800px;">
            <el-form-item label="课程名称" prop="courseName">
              <el-input v-model="questionForm.courseName" placeholder="例如：高等数学"></el-input>
            </el-form-item>
            <el-form-item label="知识点" prop="knowledgePoints">
              <el-input 
                v-model="knowledgePointsInput" 
                type="textarea" 
                :rows="4"
                placeholder="每行输入一个知识点，例如：
洛必达法则
定积分的应用
多元函数微分学"
                @input="updateKnowledgePoints"
              ></el-input>
            </el-form-item>
            <el-form-item label="题型选择" prop="questionTypes">
              <el-select 
                v-model="questionForm.questionTypes" 
                multiple
                collapse-tags
                collapse-tags-tooltip
                placeholder="请选择要生成的题型 (可多选)" 
                style="width: 100%;"
              >
                <el-option label="单选题" value="SINGLE_CHOICE"></el-option>
                <el-option label="多选题" value="MULTIPLE_CHOICE"></el-option>
                <el-option label="填空题" value="FILL_IN_THE_BLANK"></el-option>
                <el-option label="简答题" value="SHORT_ANSWER"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="每种题型数量" prop="countPerType">
              <el-input-number v-model="questionForm.countPerType" :min="1" :max="10" />
            </el-form-item>
            <el-form-item label="参考个人文档">
              <el-select 
                v-model="questionForm.personalDocumentIds" 
                multiple 
                clearable 
                filterable
                placeholder="选择已上传的文档作为出题参考" 
                style="width: 100%;"
                :loading="isLoadingPersonalDocs"
              >
                <el-option 
                  v-for="doc in personalDocuments" 
                  :key="doc.id" 
                  :label="doc.fileName" 
                  :value="doc.id"
                  :disabled="doc.processingStatus !== 'COMPLETED'"
                >
                  <span>{{ doc.fileName }}</span>
                  <el-tag 
                    :type="getStatusTag(doc.processingStatus)" 
                    size="small" 
                    style="margin-left: 8px;"
                  >
                    {{ getStatusText(doc.processingStatus) }}
                    <el-icon v-if="isProcessing(doc.processingStatus)" class="is-loading" style="margin-left: 5px;"><Loading /></el-icon>
                  </el-tag>
                </el-option>
              </el-select>
              <div class="el-form-item__tip">
                  * 仅限已完成处理的个人文档可用作参考。
              </div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="generateQuestions" :loading="isProcessingQuestions">生成试题</el-button>
              <el-button @click="resetQuestionForm">重置表单</el-button>
            </el-form-item>
        </el-form>
        <el-divider v-if="generatedQuestions.length > 0 || isProcessingQuestions" />
        <div v-if="isProcessingQuestions" v-loading="true" element-loading-text="AI 正在紧张出题中，请稍候..." style="min-height: 200px;"></div>
          <div v-if="generatedQuestions.length > 0" class="result-container" ref="questionsResultRef">
            <h3>生成结果预览</h3>
              <div v-for="(question, index) in generatedQuestions" :key="index" class="question-card">
                <!-- 
                  试题部分不需要 marked 渲染，直接显示文本，
                  因为全局的 MathJax 会自动处理这里的 LaTeX 公式
                -->
                <div class="question-stem">
                  <strong>{{ index + 1 }}. [{{ formatQuestionType(question.type) }}]</strong>
                  <p>{{ question.stem || '【题干为空】' }}</p>
                </div>
                
                <ul v-if="question.options && question.options.length > 0" class="options-list">
                  <li v-for="(option, optIndex) in question.options" :key="optIndex">
                    {{ option || '【选项为空】' }}
                  </li>
                </ul>

                <div class="answer-section">
                  <el-button size="small" @click="toggleAnswer(index)">{{ question.showAnswer ? '隐藏答案' : '显示答案' }}</el-button>
                  <div v-if="question.showAnswer" class="answer-text">
                    <strong>答案:</strong>
                    <p>{{ question.answer || '【答案为空】' }}</p>
                  </div>
                </div>
              </div>
            </div>
      </el-card>
    </el-tab-pane>
  </el-tabs>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue';
import { ElMessage } from 'element-plus';
import { generateSyllabusApi, generateQuestionsApi } from '@/api/teacher';
import { getPersonalDocumentsApi } from '@/api/common';
import { useProcessingStatus } from '@/composables/useProcessingStatus';
import { Loading } from '@element-plus/icons-vue';
import { marked } from 'marked';

const { isProcessing, getStatusText, getStatusTag } = useProcessingStatus();

const activeTab = ref('syllabus');

const syllabusSessionId = ref(null);
const questionSessionId = ref(null);

const isProcessingSyllabus = ref(false);
const isProcessingQuestions = ref(false);

const personalDocuments = ref([]);
const isLoadingPersonalDocs = ref(false);

const syllabusFormRef = ref(null);
const keyTopicsInput = ref('');
const syllabusForm = reactive({ courseName: '', courseHours: 64, targetAudience: '', keyTopics: [] });
const generatedSyllabus = ref(null);
const syllabusRules = {
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  targetAudience: [{ required: true, message: '请输入授课对象', trigger: 'blur' }],
  keyTopics: [{
    validator: (rule, value, callback) => (value && value.length > 0) ? callback() : callback(new Error('请至少输入一个核心主题')),
    trigger: 'change'
  }],
};

const questionFormRef = ref(null);
const questionsResultRef = ref(null); // 为试题结果区域添加 ref
const knowledgePointsInput = ref('');
const questionForm = reactive({
  courseName: '',
  knowledgePoints: [],
  questionTypes: [],
  countPerType: 2,
  personalDocumentIds: [],
});
const generatedQuestions = ref([]);
const questionRules = {
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  knowledgePoints: [{ required: true, type: 'array', min: 1, message: '请至少输入一个知识点', trigger: 'change' }],
  questionTypes: [{ required: true, type: 'array', min: 1, message: '请至少选择一种题型', trigger: 'change' }],
};

// ==================== START: 核心修正 ====================
/**
 * 渲染 Markdown 文本。
 * 这个函数现在被定义了，可以被模板正确调用。
 */
const renderMarkdown = (text) => {
  return text ? marked.parse(text) : '';
};
// ==================== END: 核心修正 ====================

const fetchPersonalDocuments = async () => {
  isLoadingPersonalDocs.value = true;
  try {
    const response = await getPersonalDocumentsApi({ page: 0, size: 9999 }); 
    personalDocuments.value = response.content;
  } catch (error) {
    console.error("Failed to fetch personal documents:", error);
    personalDocuments.value = [];
  } finally {
    isLoadingPersonalDocs.value = false;
  }
};

const updateKeyTopics = () => {
  syllabusForm.keyTopics = keyTopicsInput.value.split('\n').map(t => t.trim()).filter(t => t);
};

const generateSyllabus = async () => {
  if (!syllabusFormRef.value) return;
  updateKeyTopics();
  await syllabusFormRef.value.validate(async (valid) => {
    if (valid) {
      isProcessingSyllabus.value = true;
      generatedSyllabus.value = null;
      try {
        const payload = {
          ...syllabusForm,
          sessionId: syllabusSessionId.value || undefined,
        };
        const response = await generateSyllabusApi(payload);
        
        generatedSyllabus.value = response;

        if (response.sessionId) {
          syllabusSessionId.value = response.sessionId;
        }
        ElMessage.success('教学大纲生成成功！');
      } catch (error) {
        console.error("Error during syllabus generation:", error);
      } finally {
        isProcessingSyllabus.value = false;
      }
    }
  });
};

const resetSyllabusForm = () => {
  syllabusFormRef.value?.resetFields();
  keyTopicsInput.value = '';
  syllabusForm.keyTopics = [];
  generatedSyllabus.value = null;
  syllabusSessionId.value = null;
};

const updateKnowledgePoints = () => {
  questionForm.knowledgePoints = knowledgePointsInput.value.split('\n').map(p => p.trim()).filter(p => p);
};

const generateQuestions = async () => {
  if (!questionFormRef.value) return;
  updateKnowledgePoints();
  await questionFormRef.value.validate(async (valid) => {
    if (valid) {
      isProcessingQuestions.value = true;
      generatedQuestions.value = [];
      try {
        const payload = { 
          ...questionForm, 
          sessionId: questionSessionId.value || undefined,
          personalDocumentIds: questionForm.personalDocumentIds.length > 0 ? questionForm.personalDocumentIds : undefined
        };
        const response = await generateQuestionsApi(payload);
        
        generatedQuestions.value = response.generatedQuestions.map(q => ({
            ...q,
            showAnswer: false 
        }));
        
        if (response.sessionId) {
          questionSessionId.value = response.sessionId;
        }
        ElMessage.success('试题生成成功！');

        await nextTick();
        if (window.MathJax && questionsResultRef.value) {
            window.MathJax.typesetPromise([questionsResultRef.value]);
        }

      } catch (error) { 
        console.error("Error during question generation:", error);
      } finally { 
        isProcessingQuestions.value = false; 
      }
    }
  });
};

const resetQuestionForm = () => {
  questionFormRef.value?.resetFields();
  knowledgePointsInput.value = '';
  questionForm.knowledgePoints = [];
  questionForm.questionTypes = [];
  questionForm.countPerType = 2;
  questionForm.personalDocumentIds = [];
  generatedQuestions.value = [];
  questionSessionId.value = null;
};

const formatQuestionType = (type) => {
  const typeMap = {
    'SINGLE_CHOICE': '单选题', 'MULTIPLE_CHOICE': '多选题',
    'FILL_IN_THE_BLANK': '填空题', 'SHORT_ANSWER': '简答题'
  };
  return typeMap[type] || '未知题型';
};

const toggleAnswer = (index) => {
  if (generatedQuestions.value[index]) {
    generatedQuestions.value[index].showAnswer = !generatedQuestions.value[index].showAnswer;
  }
};

onMounted(() => {
  fetchPersonalDocuments();
});
</script>

<style scoped>
.tab-card {
  border: none;
}
.result-container { 
  margin-top: 20px; 
}
.markdown-content :deep(p) {
  margin-top: 0 !important;
  margin-bottom: 12px !important;
}
.question-card {
  margin-bottom: 20px;
  padding: 15px;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}
.options-list {
  list-style-type: none;
  padding-left: 0;
  margin: 10px 0;
}
.answer-section {
  margin-top: 10px;
}
.answer-text {
  margin-top: 5px;
  color: #67c23a;
  background-color: #f0f9eb;
  padding: 8px;
  border-radius: 4px;
}
.question-stem, .options-list li, .answer-text {
  line-height: 1.8;
  word-wrap: break-word;
}
.question-stem strong {
    display: block;
    margin-bottom: 8px;
}
.answer-text p {
    margin: 0;
}
.answer-text strong {
    margin-right: 8px;
}
.el-form-item__tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
}
</style>