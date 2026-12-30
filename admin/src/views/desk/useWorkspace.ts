import { ElMessage } from 'element-plus'
import { computed, onBeforeUnmount, watch, type Ref } from 'vue'
import { agentApi } from '@/api/agent'
import type { Conv, Message, Order, Ticket } from '@/api/types'
import { useRequest } from '@/composables/useRequest'
import { onLive } from '@/live/client'
import { useDeskStore } from '@/stores/desk'
import { useSessionStore } from '@/stores/session'

export interface WorkspaceData {
  ticket: Ticket
  /** 顾客在订单页直接申请退款时，没有对话 */
  conv: Conv | null
  messages: Message[]
  orders: Order[]
}

/** 这张工单走到哪了，决定能点哪些按钮：没人接、我在处理、别人在处理、结了 */
export type Stage = 'open' | 'mine' | 'others' | 'done'

/** 中间和右边两栏的数据：按选中的工单取回来，再跟着长连接更新 */
export function useWorkspace(ticketId: Ref<number | null>) {
  const session = useSessionStore()
  const desk = useDeskStore()

  async function fetchData(): Promise<WorkspaceData> {
    const { ticket } = await agentApi.ticket(ticketId.value!)
    if (!ticket.convId) return { ticket, conv: null, messages: [], orders: ticket.handoff?.orders ?? [] }

    const { conv, messages, orders } = await agentApi.conv(ticket.convId)
    // 请求在路上的时候，长连接可能又送来了一句，别被这份稍旧的数据盖掉
    const known = data.value?.conv?.id === conv.id ? data.value.messages : []
    const lastId = messages.at(-1)?.id ?? 0
    return { ticket, conv, orders, messages: [...messages, ...known.filter((m) => m.id > lastId)] }
  }

  const { data, error, loading, run } = useRequest(fetchData)

  const reload = () => (ticketId.value ? run({ silent: true }) : Promise.resolve())

  watch(
    ticketId,
    (id) => {
      data.value = undefined // 先清掉上一个，不能让客服对着旧对话打字
      if (id) void run()
    },
    { immediate: true },
  )

  const convId = computed(() => data.value?.conv?.id ?? null)
  watch(convId, (id) => desk.setActive(id))

  const stage = computed<Stage>(() => {
    const ticket = data.value?.ticket
    if (!ticket || ticket.status === 'done') return 'done'
    if (ticket.status === 'open') return 'open'
    return ticket.agentId === session.user?.id ? 'mine' : 'others'
  })

  /** 接了工单不一定能说话：退款工单的顾客可能还在和 AI 聊，这时对话没有转给客服 */
  const canReply = computed(() => {
    const conv = data.value?.conv
    return stage.value === 'mine' && conv?.status === 'human' && conv.agentId === session.user?.id
  })

  /** 有这一句就换掉，没有就加在最后。自己发的话，接口和长连接会各来一次，靠 id 认出是同一句 */
  function putMessage(message: Message) {
    const now = data.value
    if (!now || now.conv?.id !== message.convId) return
    const exists = now.messages.some((m) => m.id === message.id)
    const messages = exists
      ? now.messages.map((m) => (m.id === message.id ? message : m))
      : [...now.messages, message]
    data.value = { ...now, messages }
  }

  function putTicket(ticket: Ticket) {
    if (data.value?.ticket.id === ticket.id) data.value = { ...data.value, ticket }
  }

  const stops = [
    onLive('msg', ({ m }) => putMessage(m)),
    onLive('msg-update', ({ m }) => putMessage(m)),
    onLive('conv', ({ conv }) => {
      if (conv.id === convId.value) void reload()
    }),
    onLive('ticket', ({ ticket, action }) => {
      if (ticket.id !== data.value?.ticket.id) return
      if (action === 'taken' && ticket.agentId !== session.user?.id && stage.value === 'open') {
        ElMessage.warning(`这张被 ${ticket.agentName ?? '别的客服'} 接走了`)
      }
      putTicket(ticket)
      void reload()
    }),
    // 刚连上，或者断线重连：断开期间的话没收到，整段重取一遍
    onLive('ready', () => void reload()),
  ]

  // 看着别的标签页时来的消息算“没看”，切回来就算看过了
  function onVisible() {
    if (!document.hidden) desk.setActive(convId.value)
  }
  document.addEventListener('visibilitychange', onVisible)

  onBeforeUnmount(() => {
    stops.forEach((stop) => stop())
    document.removeEventListener('visibilitychange', onVisible)
    desk.setActive(null)
  })

  return { data, error, loading, stage, canReply, run, reload, putMessage, putTicket }
}
