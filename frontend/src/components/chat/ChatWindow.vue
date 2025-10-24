<template>
  <div class="chat-window">
    <el-scrollbar class="messages-container" ref="messagesContainerRef">
      <div v-if="messages.length === 0 && !isLoading" class="empty-chat">
        <el-empty description="暂无对话，开始聊天吧" />
      </div>
      <div v-else>
        <!--
          修改点 1:
          为每个消息的 DOM 元素添加 ref，以便在 watch 中单独触发渲染。
          :ref="el => setMessageRef(el, `${currentKey}-${index}`)"
        -->
        <div 
          v-for="(message, index) in messages" 
          :key="`${currentKey}-${index}`" 
          :class="['message', message.role]"
          :ref="el => setMessageRef(el, `${currentKey}-${index}`)"
        >
          <el-avatar class="avatar" :style="{ backgroundColor: message.role === 'user' ? '#409eff' : '#67c23a' }">
            {{ message.role === 'user' ? '你' : 'AI' }}
          </el-avatar>
          <div 
            class="message-content-wrapper" 
            :class="{ 
              'user': message.role === 'user', 
              'assistant': message.role === 'assistant' 
            }"
          >
            <div 
              class="message-content" 
              :class="{ 'user-bubble': message.role === 'user', 'assistant-bubble': message.role === 'assistant' }"
            >
              <!-- 用户消息渲染逻辑 (保持不变) -->
              <div v-if="message.role === 'user'">
                <AuthenticatedImage 
                  v-if="parseUserMessage(message).imageUrl" 
                  :src="parseUserMessage(message).imageUrl" 
                />
                <div 
                  class="user-text" 
                  v-if="parseUserMessage(message).text" 
                  :style="{ marginTop: parseUserMessage(message).imageUrl ? '8px' : '0' }"
                >
                  {{ parseUserMessage(message).text }}
                </div>
              </div>
              
              <!--
                修改点 2:
                AI 消息的渲染逻辑，使用 v-html 来展示由 `renderMixedContent` 处理后的内容。
                我们为 v-html 绑定的内容创建一个函数调用，这样可以为每条消息单独处理。
              -->
              <div 
                v-else-if="message.role === 'assistant'"
                class="markdown-body" 
                data-color-mode="light"
                v-html="renderMixedContent(message.content)"
              ></div>

            </div>
            <!-- 消息时间 (保持不变) -->
            <div v-if="message.createdAt" class="message-time">
              {{ formatChatTime(message.createdAt) }}
            </div>
          </div>
        </div>
        <!-- 加载中提示 (保持不变) -->
        <div v-if="isLoading" class="message assistant">
          <el-avatar class="avatar" style="background-color: #67c23a;">AI</el-avatar>
          <div class="message-content-wrapper assistant">
            <div class="message-content assistant-bubble loading-dots">
              <span></span><span></span><span></span>
            </div>
          </div>
        </div>
      </div>
    </el-scrollbar>

    <!-- 输入区域 (保持不变) -->
    <div class="input-area">
      <slot name="input-addons"></slot>
      <el-input
        v-model="userInput"
        placeholder="输入你的问题... (Shift + Enter 换行)"
        size="large"
        type="textarea"
        :autosize="{ minRows: 1, maxRows: 4 }"
        @keydown.enter.prevent="handleEnterKey"
        :disabled="isLoading"
      />
      <el-button 
        class="send-btn" 
        type="primary" 
        :icon="Promotion" 
        @click="handleSend" 
        :loading="isLoading" 
        :disabled="!userInput.trim() && !props.isLoading"
        circle
      />
    </div>
  </div>
</template>

<script setup>
// 修改点 3: 引入需要的模块
import { ref, watch, nextTick, toRefs, onMounted, onBeforeUnmount } from 'vue';
import { Promotion } from '@element-plus/icons-vue';
import { marked } from 'marked';
import 'github-markdown-css/github-markdown.css';
import AuthenticatedImage from './AuthenticatedImage.vue';

const props = defineProps({
  onSend: { type: Function, required: true },
  initialMessages: { type: Array, default: () => [] },
  isLoading: { type: Boolean, default: false },
  currentKey: { type: [String, Number], default: '' }
});

const { initialMessages, isLoading } = toRefs(props);
const messages = initialMessages; 
const userInput = ref('');
const messagesContainerRef = ref(null);

// ==================== START: 核心修改逻辑 ====================

// 修改点 4: 用于存储每条消息的 DOM 引用
const messageRefs = ref(new Map());
const setMessageRef = (el, key) => {
  if (el) {
    messageRefs.value.set(key, el);
  } else {
    messageRefs.value.delete(key);
  }
};
onBeforeUnmount(() => {
  messageRefs.value.clear();
});

// 修改点 5: 从 PhotoSearch.vue 移植过来的、经过验证的混合内容渲染函数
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

// 修改点 6: watch 监听器，在消息列表变化时触发 MathJax 渲染
watch(messages, async (newMessages, oldMessages) => {
  await nextTick();
  // 仅对新增加的消息进行渲染，提高效率
  const addedMessages = newMessages.slice(oldMessages.length);
  if (addedMessages.length > 0 && window.MathJax) {
    for (let i = 0; i < addedMessages.length; i++) {
        const messageIndex = oldMessages.length + i;
        const key = `${props.currentKey}-${messageIndex}`;
        const messageEl = messageRefs.value.get(key);
        if (messageEl) {
            try {
                await window.MathJax.typesetPromise([messageEl]);
            } catch(e) {
                console.error("MathJax typesetting failed for a message:", e);
            }
        }
    }
  }
  scrollToBottom(); // 确保渲染后滚动到底部
}, { deep: true });

// ==================== END: 核心修改逻辑 ====================

const parseUserMessage = (message) => {
  if (message.role !== 'user') {
    return { text: message.content, imageUrl: message.imageUrl || null };
  }
  let text = message.content || '';
  let imageUrl = message.imageUrl || null;
  if (!imageUrl) {
    const markdownImageRegex = /!\[.*?\]\((http.*?)\)/;
    const match = text.match(markdownImageRegex);
    if (match && match[1]) {
      imageUrl = match[1];
      text = text.replace(markdownImageRegex, '').trim();
    }
  }
  return { text, imageUrl };
};

const formatChatTime = (timeString) => {
  if (!timeString) return '';
  const date = new Date(timeString);
  const hours = String(date.getHours()).padStart(2, '0');
  const minutes = String(date.getMinutes()).padStart(2, '0');
  return `${hours}:${minutes}`;
};

const scrollToBottom = () => {
  nextTick(() => {
    const containerEl = messagesContainerRef.value?.$el;
    if (containerEl) {
      const scrollWrapper = containerEl.querySelector('.el-scrollbar__wrap');
      if (scrollWrapper) {
        scrollWrapper.scrollTop = scrollWrapper.scrollHeight;
      }
    }
  });
};

const handleSend = () => {
  if (!userInput.value.trim() || props.isLoading) return;
  props.onSend(userInput.value);
  userInput.value = '';
};

const handleEnterKey = (event) => {
  if (event.shiftKey) {
    return;
  }
  event.preventDefault();
  handleSend();
};

onMounted(() => {
  // 首次加载时，对所有现有消息进行一次渲染
  nextTick(async () => {
    if (window.MathJax && messageRefs.value.size > 0) {
        const elementsToRender = Array.from(messageRefs.value.values());
        try {
            await window.MathJax.typesetPromise(elementsToRender);
        } catch(e) {
            console.error("MathJax initial typesetting failed:", e);
        }
    }
    scrollToBottom();
  });
});

</script>

<style scoped>
/* 样式保持不变 */
.chat-window { display: flex; flex-direction: column; height: 100%; background-color: #f5f7fa; }
.messages-container { flex-grow: 1; padding: 20px; }
.empty-chat { display: flex; justify-content: center; align-items: center; height: 100%; color: #c0c4cc; }
.message { display: flex; margin-bottom: 15px; width: 100%; align-items: flex-start; }
.message.user { flex-direction: row-reverse; }
.avatar { flex-shrink: 0; margin: 0 10px; }
.message-content-wrapper { max-width: 75%; display: flex; flex-direction: column; }
.message-content-wrapper.user { align-items: flex-end; }
.message-content-wrapper.assistant { align-items: flex-start; }
.message-content { padding: 10px 15px; border-radius: 12px; line-height: 1.6; word-wrap: break-word; box-shadow: 0 2px 5px rgba(0,0,0,0.08); text-align: left; margin-bottom: 4px; }
.user-bubble { background-color: #d9ecff; color: #333; }
.assistant-bubble { background-color: #ffffff; }
.user-text { white-space: pre-wrap; }
.message-time { font-size: 12px; color: #c0c4cc; padding: 0 5px; }
.input-area { display: flex; align-items: flex-end; padding: 10px 15px; border-top: 1px solid #e0e0e0; background-color: #fff; position: relative; }
.send-btn { margin-left: 10px; flex-shrink: 0; }
.loading-dots span { display: inline-block; width: 8px; height: 8px; border-radius: 50%; background-color: #909399; margin: 0 2px; animation: bounce 1.4s infinite ease-in-out both; }
.loading-dots span:nth-of-type(1) { animation-delay: -0.32s; }
.loading-dots span:nth-of-type(2) { animation-delay: -0.16s; }
@keyframes bounce { 0%, 80%, 100% { transform: scale(0); } 40% { transform: scale(1.0); } }

/* 
  为 .markdown-body 添加一些样式，使其在聊天气泡中看起来更和谐。
  这些样式与 PhotoSearch 页面基本一致。
*/
.markdown-body {
  background-color: transparent !important;
  padding: 0 !important;
  border: none !important;
  font-size: 14px;
}
.markdown-body :deep(*) {
  color: #24292F !important;
  background-color: transparent !important;
}
.markdown-body :deep(p) {
  margin-top: 0 !important;
  margin-bottom: 12px !important;
}
.markdown-body :deep(ol),
.markdown-body :deep(ul) {
  padding-left: 2em !important;
  margin-top: 0 !important;
  margin-bottom: 12px !important;
}
.markdown-body :deep(li) {
  margin-top: 0.25em !important;
}
.markdown-body :deep(h1), .markdown-body :deep(h2), .markdown-body :deep(h3) {
    border-bottom-color: #d8dee4 !important;
    margin-top: 20px !important;
    margin-bottom: 12px !important;
}
.markdown-body :deep(a) {
    color: #0969da !important;
}
.markdown-body :deep(code), .markdown-body :deep(pre) {
    background-color: #f6f8fa !important;
    font-size: 13px;
}
</style>