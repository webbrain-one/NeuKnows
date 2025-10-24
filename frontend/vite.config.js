import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  
  // 路径别名配置
  resolve: {
    alias: {
      // 设置 @ 指向 src 目录
      '@': path.resolve(__dirname, './src'),
    },
  },

  // 开发服务器配置
  server: {
    // 设置服务器端口号
    port: 3000,
    // 可选：设置服务启动时是否自动打开浏览器
    open: true,
    // 可选：设置代理，用于解决跨域问题（如果需要）
    // proxy: {
    //   '/api': {
    //     target: 'http://localhost:8080', // 你的后端服务地址
    //     changeOrigin: true,
    //     rewrite: (path) => path.replace(/^\/api/, '') // 如果后端接口没有 /api 前缀，可以重写路径
    //   }
    // }
  },
})