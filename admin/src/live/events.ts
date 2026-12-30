import type { Conv, Message, Ticket } from '@/api/types'

// 长连接里后端会推来的消息，t 是类型。完整的表在 docs/接口说明.md 第六节。
// AI 一个字一个字往外说的那几种（ai-start、ai-delta……）是给顾客看的，这边用不上，没有写。
export interface LiveEvents {
  /** 登录成功。断线重连以后也会再来一次，这时要把断开期间漏掉的补上 */
  ready: { userId: number; role: string; heartbeatSeconds: number }
  'auth-fail': { msg: string }
  kicked: { msg: string }
  /** 我接手的对话里来了一句 */
  msg: { m: Message }
  /** 某一句变了，例如退款申请单从“等处理”变成“已同意” */
  'msg-update': { m: Message }
  conv: { conv: Conv }
  /** new 新来的，taken 被人接了，done 结了，update 内容变了（前情小结是后补的） */
  ticket: { ticket: Ticket; action: 'new' | 'taken' | 'done' | 'update' }
}
