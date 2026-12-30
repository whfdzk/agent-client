import { defineConfig, loadEnv } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

export default defineConfig(({ mode }) => {
  // 既认 .env.local 里写的，也认命令行里临时设的环境变量
  const env = loadEnv(mode, process.cwd(), 'VITE_')
  const port = Number(env.VITE_PORT || 5174)
  const api = env.VITE_API || 'http://localhost:8080'

  return {
    // 打包后的资源用相对路径，放到网站的任何一级目录下都能打开
    base: './',
    plugins: [uni()],
    server: {
      port,
      host: true, // 手机连同一个 WiFi，用电脑的局域网地址也能打开
      strictPort: true, // 端口被占就直接报错，免得悄悄换了端口，打开的还是别人的页面
      proxy: {
        '/api': { target: api, changeOrigin: true, xfwd: true }, // xfwd：把浏览器真正访问的主机名带给后端
      },
    },
  }
})
