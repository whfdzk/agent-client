/**
 * 一次对话的数据，和对它的基本操作。
 * 正在进行的那次、翻出来看的以前某一次，用的是同一套，所以单独放在这里。
 */
import { api } from '../api'

const PAGE = 50 // 后端一次最多给这么多条

export const newThread = () => ({
  conv: null,
  messages: [], // 服务器上已经有的，按 id 从小到大
  pending: [], // 我发的、服务器还没确认的
  stream: null, // 小满正在说的话
  loading: false,
  error: '',
  hasOlder: false,
  loadingOlder: false,
  atBottom: true, // 滚到底了没有，由消息列表组件来改
  newCount: 0, // 没在底部时来了几条
  scrollId: 0, // 每次加一，消息列表就滚到底
})

export const toBottom = (thread) => thread.scrollId++

export const lastId = (thread) => thread.messages.at(-1)?.id || 0

/** 放进一条消息。已经有的就更新它。返回是不是新的 */
export function putMessage(thread, m) {
  const i = thread.messages.findIndex((x) => x.id === m.id)
  if (i >= 0) {
    thread.messages[i] = m
    return false
  }
  thread.messages.push(m)
  // 补漏的和刚推来的可能前后颠倒着到，按 id 排一下就对了
  thread.messages.sort((a, b) => a.id - b.id)
  return true
}

/** 换上一整份：最近 50 条 */
export function fillThread(thread, conv, messages) {
  Object.assign(thread, {
    conv,
    messages: [...messages].sort((a, b) => a.id - b.id),
    pending: [],
    stream: null,
    hasOlder: messages.length >= PAGE,
    atBottom: true,
    newCount: 0,
  })
  toBottom(thread)
}

/** 翻出以前的某一次。conv 从历史列表里找，太久以前的列表里没有，那就只看得到聊天内容 */
export async function loadPast(thread, convId, conv) {
  thread.loading = true
  thread.error = ''
  try {
    // “比一个特别大的编号更早的”，要到的就是最后 50 条
    const messages = await api.messages(convId, { before: Number.MAX_SAFE_INTEGER })
    fillThread(thread, conv || { id: convId, status: 'closed', title: '', createdAt: messages[0]?.at }, messages)
  } catch (e) {
    thread.error = e.message
  } finally {
    thread.loading = false
  }
}

/** 往前翻一页。beforeInsert 在新内容插进去之前调，让列表记下当时的高度。返回有没有翻到 */
export async function loadOlder(thread, beforeInsert) {
  if (!thread.hasOlder || thread.loadingOlder || !thread.messages.length) return false
  thread.loadingOlder = true
  try {
    const older = await api.messages(thread.conv.id, { before: thread.messages[0].id })
    thread.hasOlder = older.length >= PAGE
    beforeInsert()
    older.forEach((m) => putMessage(thread, m))
    return older.length > 0
  } catch (e) {
    return false // 没翻到，他再往上滚一下会重试
  } finally {
    thread.loadingOlder = false
  }
}

/** 断线这段时间漏掉的，从手里最后一条往后要，直到要完。每一条交给 receive 处理 */
export async function fetchMissed(thread, receive) {
  const convId = thread.conv.id
  let more = true
  while (more && thread.conv?.id === convId) {
    const list = await api.messages(convId, { after: lastId(thread) })
    list.forEach(receive)
    more = list.length >= PAGE
  }
}
