/** 总开关：登录后连上服务器、把推来的消息分给各个 store；退出时全部收拾干净 */
import { api } from '../api'
import { setAuth } from '../api/http'
import { socket } from '../live/socket'
import { goLogin } from '../utils/nav'
import { catchUp, onAiDelta, onAiEnd, onAiStart, onAiStep, onConv, onLost, onMsg, onMsgUpdate, resetChat } from './chat'
import { loadConfig } from './config'
import { resetHistory } from './history'
import { clearSession, session } from './session'
import { loadTickets, onTicket, resetTickets, tickets } from './tickets'

socket.on('ready', () => {
  loadConfig()
  catchUp()
  if (tickets.loaded) loadTickets()
})
socket.on('lost', onLost)
socket.on('msg', onMsg)
socket.on('msg-update', onMsgUpdate)
socket.on('conv', onConv)
socket.on('ticket', onTicket)
socket.on('ai-start', onAiStart)
socket.on('ai-step', onAiStep)
socket.on('ai-delta', onAiDelta)
socket.on('ai-end', onAiEnd)
socket.on('auth-fail', (f) => leave(f.msg || '登录过期了，请重新登录'))
socket.on('kicked', (f) => leave(f.msg || '这个账号已经停用'))

export const startApp = () => socket.connect(session.token)

/** 登录没了，回登录页。notice 是原因，会显示在登录页上 */
function leave(notice) {
  if (!session.token) return // 几个请求同时发现登录过期，只处理第一次
  socket.close()
  clearSession(notice)
  resetChat()
  resetHistory()
  resetTickets()
  goLogin()
}

export async function logout() {
  await api.logout().catch(() => {}) // 没网也要能退出
  leave('')
}

setAuth({ onExpired: leave })
