/**
 * 正在进行的这次咨询：取消息、提问、听小满说话、转人工、打分。
 * 页面怎么换它都在，所以去看一眼工单再回来，内容和滚动位置的状态都不丢。
 */
import { reactive } from 'vue'
import { api } from '../api'
import { socket } from '../live/socket'
import { attempt, toast } from '../utils/feedback'
import { loadHistory } from './history'
import { fetchMissed, fillThread, lastId, newThread, putMessage, toBottom } from './thread'

const extra = () => ({
  watching: false, // 人是不是正看着聊天页
  unseen: 0, // 没看着的时候来了几条
  movedOn: false, // 断线期间这次咨询已经结束，服务器那边开了新的一次
  busy: '', // 正在做哪个动作，按钮用它来防连点：transfer、new
  order: null, // 从“我的订单”带过来、准备问的订单
  draft: '', // 输入框里还没发的字，去别的页面转一圈回来还在
})

export const live = reactive({ ...newThread(), ...extra() })

export const resetChat = () => Object.assign(live, newThread(), extra())

// ---------- 取这次咨询 ----------

let loading = null

/** 进聊天页时调。已经取过就不再取，后面的变化都会推过来 */
export const openLive = () => (live.conv ? Promise.resolve() : loadLive())

/** 同时调好几次也只发一个请求 */
export const loadLive = () => (loading ||= fetchLive().finally(() => (loading = null)))

async function fetchLive() {
  live.loading = true
  live.error = ''
  try {
    const { conv, messages } = await api.currentChat()
    fillThread(live, conv, messages)
    live.movedOn = false
  } catch (e) {
    live.error = e.message
  } finally {
    live.loading = false
  }
}

/** 长连接每次就绪都调：把没收到的补回来 */
export async function catchUp() {
  // 页面取消息可能还在路上。等它回来再补，不然取消息之后、连上之前的那几条就漏了
  if (loading) await loading
  if (!live.conv) return loadLive()
  const convId = live.conv.id
  try {
    await fetchMissed(live, receive)
    if (live.conv.status === 'closed') return
    // 退款申请单的状态、这次咨询的状态也可能变了，重新要一份最近的
    const now = await api.currentChat()
    if (live.conv?.id !== convId) return
    if (now.conv.id === convId) {
      live.conv = now.conv
      now.messages.forEach(receive)
    } else {
      live.conv.status = 'closed'
      live.movedOn = true
    }
  } catch (e) {
    // 又断了。下次连上还会再补
  }
}

/** 结束现在的，开始新的 */
export async function startNew() {
  if (live.busy) return false
  if (['waiting', 'human'].includes(live.conv?.status)) {
    toast('这件事客服还在处理，先聊完再开始新的')
    return false
  }
  live.busy = 'new'
  // 服务器那边已经是新的一次了，直接拿来用，再新建会多出一条空的
  const done = await attempt(() => (live.movedOn ? api.currentChat() : api.newChat()))
  live.busy = ''
  if (!done) return false
  fillThread(live, done.conv, done.messages)
  live.movedOn = false
  loadHistory()
  return true
}

// ---------- 提问 ----------

let nextKey = 1

/** 发一句话。先显示出来，再等服务器确认 */
export function sendText(text) {
  if (!live.conv) return
  live.pending.push({ key: nextKey++, convId: live.conv.id, text, afterId: lastId(live), state: 'sending', error: '' })
  toBottom(live)
  return deliver(live.pending.at(-1))
}

/** 按钮替他说的话：常见问题、“我想退款”。小满正在说话时先不插嘴 */
export function ask(text) {
  if (live.stream) return toast('等小满说完，或者先点“停下”')
  if (live.conv?.status === 'closed') return toast('这次咨询已经结束了，先开始新的')
  return sendText(text)
}

export async function deliver(item) {
  item.state = 'sending'
  // 回答是从长连接过来的，等它就绪再问。等不到也照发，回答在重新连上以后会补回来
  await socket.whenReady(3000)
  try {
    const m = await api.send(item.convId, item.text)
    if (live.conv?.id === item.convId) receive(m)
  } catch (e) {
    Object.assign(item, { state: 'failed', error: e.message })
  }
}

export const forget = (item) => (live.pending = live.pending.filter((p) => p.key !== item.key))

/**
 * 服务器上有了这句话，就把“发送中”的那条去掉。
 * 有时请求显示失败，其实服务器收到了，只是回信丢在了路上，补漏时也靠这里认出来，不会出现两遍。
 * 认的办法：同样的话，而且是在我按下发送以后才有的。
 */
function settle(m) {
  if (m.sender !== 'customer') return
  const i = live.pending.findIndex((p) => p.text === m.content.text && m.id > p.afterId)
  if (i >= 0) live.pending.splice(i, 1)
}

// ---------- 收消息 ----------

function receive(m) {
  const isNew = putMessage(live, m)
  settle(m)
  if (!isNew || m.sender === 'customer') return
  if (!live.atBottom) live.newCount++
  if (m.sender !== 'system' && (!live.watching || document.visibilityState === 'hidden')) live.unseen++
}

export function onMsg({ m }) {
  if (m.convId !== live.conv?.id) return
  receive(m)
  // 说完了，真正的消息也到了，正在出字的那张便签就用不着了
  if (m.sender === 'ai' && live.stream?.ended) live.stream = null
}

export function onMsgUpdate({ m }) {
  if (m.convId === live.conv?.id) putMessage(live, m)
}

export function onConv({ conv }) {
  if (conv.id !== live.conv?.id) return
  live.conv = conv
  // 转了人工，小满那段就不会再有正式的消息来换它了
  if (conv.status !== 'ai' && live.stream?.ended) live.stream = null
  if (conv.status === 'closed') loadHistory()
}

// ---------- 小满正在说的话 ----------

let finished = '' // 最近说完的是哪一段

function streamOf(f) {
  if (f.convId !== live.conv?.id || f.streamId === finished) return null
  if (live.stream?.streamId !== f.streamId) {
    // 没收到“开始”就来了字，说明是中途才连上的，前面缺了一截。partial 时只说“正在回答”，不显示半句话
    live.stream = { streamId: f.streamId, step: '', text: '', partial: f.t !== 'ai-start', ended: false, stopping: false }
  }
  return live.stream
}

export const onAiStart = (f) => streamOf(f)

export function onAiStep(f) {
  const s = streamOf(f)
  if (s) s.step = f.text
}

export function onAiDelta(f) {
  const s = streamOf(f)
  if (!s) return
  s.text += f.text
  s.step = ''
}

export function onAiEnd(f) {
  const s = streamOf(f)
  if (!s) return
  s.ended = true
  finished = f.streamId
  // 正常情况马上就有真正的消息来换它。万一没来，也不能一直挂着
  setTimeout(() => dropStream(f.streamId), 4000)
}

function dropStream(streamId) {
  if (live.stream?.streamId !== streamId) return
  live.stream = null
  fetchMissed(live, receive).catch(() => {})
}

/**
 * 聊天页开着时调，返回“不看了”。
 * 从聊天页跳到新的聊天页时，新页面先打开、旧页面后关掉，所以要认清是谁说的“不看了”，不能让旧的关掉新的
 */
let watcher = 0
export function watchLive() {
  const me = ++watcher
  live.watching = true
  live.unseen = 0
  return () => {
    if (me === watcher) live.watching = false
  }
}

// 从别的标签页切回来，正好停在聊天页，就算看到了
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'visible' && live.watching) live.unseen = 0
})

/** 断线时中间的字已经丢了，接着显示会缺一截。干脆去掉，重新连上以后等完整的那条 */
export const onLost = () => (live.stream = null)

export async function stopStream() {
  const s = live.stream
  if (!s || s.stopping) return
  s.stopping = true
  const ok = await attempt(() => api.stop(s.streamId).then(() => true))
  if (!ok) return (s.stopping = false)
  setTimeout(() => dropStream(s.streamId), 4000)
}

// ---------- 别的动作 ----------

export async function transfer() {
  if (live.busy) return
  live.busy = 'transfer'
  const conv = await attempt(() => api.transfer(live.conv.id))
  live.busy = ''
  if (conv) live.conv = conv
  toBottom(live)
}

/** 点有用、没用，再点一下是取消。先改界面，没成功再改回去 */
export async function giveFeedback(m, value) {
  const before = m.feedback
  m.feedback = before === value ? 0 : value
  const ok = await attempt(() => api.feedback(m.id, m.feedback).then(() => true))
  if (!ok) m.feedback = before
}

/** 提交退款申请。m 是 AI 填好的那张申请单 */
export async function submitRefund(m, reason) {
  const done = await attempt(() => api.submitRefund({ orderId: m.content.order.id, reason, messageId: m.id }))
  if (!done) return
  // 推送也会来更新这张单子。这里先改，免得推送晚到时他又点一次
  const now = live.messages.find((x) => x.id === m.id)
  if (now && !now.content.refundId) Object.assign(now.content, { reason, refundId: done.refundId, status: 'pending' })
  if (live.conv && !live.conv.ticketId) live.conv.ticketId = done.ticketId
}

export async function rate(conv, rating) {
  const ok = await attempt(() => api.rate(conv.id, rating).then(() => true))
  if (ok) conv.rating = rating
}

/** 从“我的订单”点了“问问客服”：把订单带到聊天页。上次的已经结束就开一次新的 */
export async function askAbout(order) {
  await openLive()
  if (live.conv?.status === 'closed' && !(await startNew())) return false
  live.order = order
  return true
}
