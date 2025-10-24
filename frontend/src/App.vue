<template>
  <router-view />
</template>

<script setup>
// 这里不需要任何 script 内容，因为所有逻辑都在路由和视图中处理。
</script>

<!-- /src/App.vue -->
<style>
/* 移除 scoped，使其成为全局样式 */
html, body, #app {
  margin: 0;
  padding: 0;
  height: 100%;
  width: 100%;
  /* 在这里设置全局的、符合人体工学的背景色 */
  background-color: #dce3ee;
}
</style>