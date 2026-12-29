import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 前后端分离：前端只负责页面，所有数据都通过 /api 请求后端（Spring Boot，端口 8080）
// 开发时由 Vite 代理把 /api 转发到后端，避免跨域；打包后由 nginx 等做同样的反向代理
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
