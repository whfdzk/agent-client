import { http, SLOW } from './http'
import type {
  ConvDetail,
  Desk,
  Message,
  Page,
  PageQuery,
  Risk,
  SearchHit,
  Suggestion,
  Ticket,
  TicketDetail,
  TicketStatus,
} from './types'

const BASE = '/api/agent'

export interface TicketFilters {
  status?: TicketStatus
  risk?: Risk
  /** 只看自己接的 */
  mine?: boolean
}

/** 客服用的接口，管理员也能调。顺序和 docs/接口说明.md 第四节一样 */
export const agentApi = {
  desk: () => http.get<Desk>(`${BASE}/desk`),
  take: (ticketId: number) => http.post<Ticket>(`${BASE}/tickets/${ticketId}/take`),

  // 对话
  conv: (convId: number) => http.get<ConvDetail>(`${BASE}/convs/${convId}`),
  send: (convId: number, text: string) => http.post<Message>(`${BASE}/convs/${convId}/send`, { text }),
  suggest: (convId: number) => http.post<Suggestion>(`${BASE}/convs/${convId}/suggest`, undefined, SLOW),

  // 结单、交还。勾了“教给 AI”要等模型写草稿，所以放宽等待时间
  done: (ticketId: number, resolution: string, learn: boolean) =>
    http.post<{ ticket: Ticket; draftId: number | null }>(
      `${BASE}/tickets/${ticketId}/done`,
      { resolution, learn },
      SLOW,
    ),
  back: (ticketId: number) => http.post<Ticket>(`${BASE}/tickets/${ticketId}/back`),

  // 工单
  tickets: (query: PageQuery & TicketFilters) => http.get<Page<Ticket>>(`${BASE}/tickets`, query),
  ticket: (ticketId: number) => http.get<TicketDetail>(`${BASE}/tickets/${ticketId}`),

  // 退款
  approveRefund: (refundId: number, note: string) =>
    http.post<Ticket>(`${BASE}/refunds/${refundId}/approve`, { note }),
  rejectRefund: (refundId: number, note: string) =>
    http.post<Ticket>(`${BASE}/refunds/${refundId}/reject`, { note }),

  search: (q: string) => http.get<SearchHit[]>(`${BASE}/search`, { q }),
}
