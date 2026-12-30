import { fileURLToPath, URL } from 'node:url'
import vue from '@vitejs/plugin-vue'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  // loadEnv 会把 .env 文件和命令行里的环境变量合在一起，两边都有时以命令行为准
  const env = loadEnv(mode, process.cwd(), 'VITE_')
  const port = Number(env.VITE_PORT) || 5173

  // /api 由这里转给后端，浏览器觉得自己一直在访问同一个地址，就没有跨域问题。
  // 长连接不走这里，浏览器直接连后端（见 src/live/client.ts），少转一手，断线时也更好查。
  const proxy = {
    '/api': { target: env.VITE_API || 'http://localhost:8080', changeOrigin: true },
  }

  return {
    plugins: [vue()],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    // strictPort：端口被占了就直接报错，不要悄悄换一个，免得打开的是旧页面还不知道
    server: { port, strictPort: true, proxy },
    preview: { port, strictPort: true, proxy },
    build: {
      chunkSizeWarningLimit: 1100,
      rollupOptions: {
        output: {
          // 第三方库很少变，单独打包，改了业务代码后浏览器还能用缓存里的它们
          manualChunks: {
            vue: ['vue', 'vue-router', 'pinia', 'axios'],
            element: ['element-plus', '@element-plus/icons-vue'],
          },
        },
      },
    },
  }
})
