/** 工单的状态和退款的状态，用顾客看得懂的话说 */
export const TICKET_STATUS = {
  open: { text: '等客服接', tone: 'warn' },
  doing: { text: '客服在处理', tone: 'agent' },
  done: { text: '已解决', tone: 'ok' },
}

export const REFUND_STATUS = {
  pending: { text: '退款等客服看', tone: 'warn' },
  approved: { text: '已同意退款', tone: 'ok' },
  rejected: { text: '没有同意退款', tone: 'danger' },
}
