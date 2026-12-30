/** 店名、AI 的名字、常见问题这些，由后端给。没取到就先用这里写的 */
import { reactive } from 'vue'
import { api } from '../api'

export const config = reactive({
  shopName: '暖禾小家电',
  botName: '小满',
  aiDemo: false,
  quickQuestions: [],
})

let loaded = false

export async function loadConfig() {
  if (loaded) return
  try {
    const { shopName, botName, aiDemo, quickQuestions } = await api.clientConfig()
    Object.assign(config, { shopName, botName, aiDemo, quickQuestions: quickQuestions || [] })
    loaded = true
  } catch (e) {
    // 取不到也能聊，等长连接连上时再取一次
  }
}
