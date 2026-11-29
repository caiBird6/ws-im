import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5175,
    open: true,
    proxy: {
      // 后端 context-path 就是 /api/v1，所以原样转发，不需要 rewrite
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true
      }
    }
  }
})
