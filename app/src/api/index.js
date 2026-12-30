/** 后端接口清单，和 docs/接口说明.md 一一对应。页面里不直接写路径 */
import { http } from './http'

export const api = {
  // 登录
  login: (form) => http.post('/api/auth/login', form),
  register: (form) => http.post('/api/auth/register', form),
  logout: () => http.post('/api/auth/logout'),
  clientConfig: () => http.get('/api/client-config'),

  // 聊天。where 是 { before } 或 { after }
  currentChat: () => http.get('/api/chat/current'),
  newChat: () => http.post('/api/chat/new'),
  messages: (convId, where) => http.get(`/api/chat/${convId}/messages?${new URLSearchParams(where)}`),
  send: (convId, text) => http.post('/api/chat/send', { convId, text }),
  stop: (streamId) => http.post('/api/chat/stop', { streamId }),
  transfer: (convId) => http.post('/api/chat/transfer', { convId }),
  feedback: (messageId, value) => http.post('/api/chat/feedback', { messageId, value }),
  rate: (convId, rating) => http.post('/api/chat/rate', { convId, rating }),
  history: () => http.get('/api/chat/history'),

  // 订单、退款、工单、知识库原文
  orders: () => http.get('/api/orders'),
  submitRefund: (form) => http.post('/api/refunds', form),
  tickets: () => http.get('/api/tickets'),
  ticket: (id) => http.get(`/api/tickets/${id}`),
  doc: (id) => http.get(`/api/docs/${id}`),
}
