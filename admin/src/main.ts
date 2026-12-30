import 'element-plus/dist/index.css'
import './styles/index.scss'

import ElementPlus, { ElMessage } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import { createPinia } from 'pinia'
import { createApp } from 'vue'
import App from './App.vue'
import { setSessionEndHandler } from './api/http'
import { router } from './router'
import { useSessionStore } from './stores/session'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })

// 接口返回 401、长连接说登录无效、账号被停用，都走这里回登录页
setSessionEndHandler((reason) => {
  const session = useSessionStore()
  // 一个页面会同时发好几个请求，它们会一起失败。第一个处理完就没有登录信息了，后面的直接忽略，提示只弹一次
  if (!session.token) return
  session.clear()
  ElMessage.warning(reason)
  void router.push({ name: 'login', query: { next: router.currentRoute.value.fullPath } })
})

app.mount('#app')
