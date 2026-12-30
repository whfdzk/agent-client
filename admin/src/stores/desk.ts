import { defineStore } from 'pinia'
import { computed, reactive, ref } from 'vue'
import { agentApi } from '@/api/agent'
import type { Citation, Conv, Message, Ticket } from '@/api/types'
import { errorText } from '@/composables/useRequest'

/**
 * 左栏“我在处理”里的一行。conv 是空的，说明这张工单没有要我回的对话：
 * 退款申请单不用聊天也能处理，顾客可能是在订单页直接提交的，也可能还在和 AI 接着聊。
 */
export interface MyItem {
  ticket: Ticket
  conv: Conv | null
}

/** 回复框里写了一半的话。每段对话各存一份，切去看别人再回来还在 */
export interface Draft {
  text: string
  /** 正在等 AI 给建议 */
  thinking: boolean
  /** 最近一次 AI 建议用了哪些出处。before 是填进来之前客服自己写的，点“换回我写的”用 */
  suggestion: { demo: boolean; citations: Citation[]; before: string } | null
}

/**
 * 工作台左栏的数据。放在全局，是因为客服翻别的页面时，也要知道来了新工单。
 *
 * 长连接只当“有变化了”的信号，收到就重新取一遍列表，而不是自己照着消息去增删。
 * 多取一次很便宜；自己增删的话，漏掉一条消息，列表就一直是错的。
 */
export const useDeskStore = defineStore('desk', () => {
  const waiting = ref<Ticket[]>([])
  const mine = ref<MyItem[]>([])
  const doneToday = ref(0)
  const avgMinutes = ref<number | null>(null)
  const loaded = ref(false)
  const error = ref('')

  /** 每段对话有几句没看，键是对话编号 */
  const unread = reactive<Record<number, number>>({})
  /** 正在看的是哪一段，看着的不算没看 */
  const activeConvId = ref<number | null>(null)
  const unreadTotal = computed(() => mine.value.reduce((sum, { conv }) => sum + (conv ? (unread[conv.id] ?? 0) : 0), 0))

  const drafts = reactive<Record<number, Draft>>({})
  function draftOf(convId: number) {
    drafts[convId] ??= { text: '', thinking: false, suggestion: null }
    return drafts[convId]
  }

  async function refresh() {
    try {
      // desk 里的“我正在处理的”只有对话，没有期限，也没有不用聊天的退款工单，所以再取一份我的工单拼起来
      const [desk, doing] = await Promise.all([
        agentApi.desk(),
        agentApi.tickets({ page: 1, size: 100, status: 'doing', mine: true }),
      ])
      waiting.value = desk.waiting
      doneToday.value = desk.doneToday
      avgMinutes.value = desk.avgMinutes
      mine.value = doing.list.map((ticket) => ({
        ticket,
        conv: desk.mine.find((conv) => conv.ticketId === ticket.id) ?? null,
      }))
      loaded.value = true
      error.value = ''
    } catch (e) {
      error.value = errorText(e)
    }
  }

  let timer: number | undefined
  /** 一件事常常连着来两三条消息，等 0.3 秒，合成一次取 */
  function refreshSoon() {
    window.clearTimeout(timer)
    timer = window.setTimeout(refresh, 300)
  }

  /** 我的对话里来了一句。返回这句是不是需要提醒 */
  function receive(message: Message) {
    const conv = mine.value.find((item) => item.conv?.id === message.convId)?.conv
    if (!conv) return false
    conv.lastText = message.content.text
    const looking = activeConvId.value === conv.id && !document.hidden
    if (message.sender !== 'customer' || looking) return false
    unread[conv.id] = (unread[conv.id] ?? 0) + 1
    return true
  }

  function setActive(convId: number | null) {
    activeConvId.value = convId
    if (convId !== null) delete unread[convId]
  }

  /** 退出登录时清空，免得换个人登录还看到上一个人的 */
  function reset() {
    waiting.value = []
    mine.value = []
    loaded.value = false
    activeConvId.value = null
    for (const record of [unread, drafts]) {
      Object.keys(record).forEach((id) => delete record[Number(id)])
    }
  }

  return {
    waiting, mine, doneToday, avgMinutes, loaded, error, unread, unreadTotal,
    refresh, refreshSoon, receive, setActive, draftOf, reset,
  }
})
