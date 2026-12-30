/** 我的工单 */
import { reactive } from 'vue'
import { api } from '../api'

export const tickets = reactive({
  list: [],
  loading: false,
  loaded: false,
  error: '',
  news: false, // 有新进展还没看，标签上要点个点
  changed: { id: 0, times: 0 }, // 刚有进展的是哪张，工单详情页看着它来刷新
})

export async function loadTickets() {
  if (tickets.loading) return
  tickets.loading = true
  tickets.error = ''
  try {
    tickets.list = (await api.tickets()).list
    tickets.loaded = true
  } catch (e) {
    tickets.error = e.message
  } finally {
    tickets.loading = false
  }
}

/** 长连接推来的：某张工单有进展 */
export function onTicket({ ticket }) {
  const i = tickets.list.findIndex((t) => t.id === ticket.id)
  if (i >= 0) tickets.list[i] = ticket
  else tickets.list.unshift(ticket)
  tickets.news = true
  tickets.changed = { id: ticket.id, times: tickets.changed.times + 1 }
}

export const resetTickets = () => Object.assign(tickets, { list: [], loaded: false, error: '', news: false })
