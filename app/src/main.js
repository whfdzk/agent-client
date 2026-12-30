import { createSSRApp } from 'vue'
import App from './App.vue'

// uni-app 规定入口要导出 createApp，由框架自己来调用
export function createApp() {
  const app = createSSRApp(App)
  return { app }
}
