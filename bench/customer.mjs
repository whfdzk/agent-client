// 装成一个顾客：问一句，等到有结果
import WebSocket from 'ws'
import { API, makeApi, sleep } from './lib.mjs'

/** 连上长连接，收到的帧都放进 frames */
export function connect(token) {
  return new Promise((resolve, reject) => {
    const ws = new WebSocket(API.replace('http', 'ws') + '/ws')
    ws.frames = []
    ws.on('open', () => ws.send(JSON.stringify({ t: 'auth', token })))
    ws.on('error', reject)
    ws.on('close', () => clearInterval(ws.beat))
    ws.on('message', (data) => {
      const f = JSON.parse(data.toString())
      if (f.t === 'auth-fail') return reject(new Error(f.msg))
      if (f.t === 'ready') {
        ws.beat = setInterval(() => ws.readyState === 1 && ws.send('{"t":"ping"}'), 15000)
        return resolve(ws)
      }
      ws.frames.push(f)
      ws.onFrame?.(f)
    })
  })
}

export class Customer {
  static async open(token) {
    const c = new Customer()
    c.api = makeApi(token)
    c.ws = await connect(token)
    c.conv = (await c.api.get('/api/chat/current')).conv
    return c
  }

  /** 问一句。返回 { kind, text, citations, ms }，kind：answer AI 答了，transfer 转人工了，blocked 不让问了 */
  async ask(text, timeout = 30000) {
    const t0 = Date.now()
    const result = new Promise((resolve, reject) => {
      const timer = setTimeout(() => reject(new Error('等太久没回答：' + text)), timeout)
      this.ws.onFrame = (f) => {
        const done = (r) => (clearTimeout(timer), (this.ws.onFrame = null), resolve({ ms: Date.now() - t0, ...r }))
        if (f.t === 'msg' && f.m.sender === 'ai') {
          const c = f.m.content
          const kind = c.text.includes('次数用完') || c.text.includes('歇一分钟') ? 'blocked' : 'answer'
          done({ kind, id: f.m.id, type: f.m.type, ...c, text: c.text })
        }
        if (f.t === 'conv' && f.conv.status === 'waiting') {
          this.conv = f.conv
          done({ kind: 'transfer', ticketId: f.conv.ticketId })
        }
      }
    })
    await this.api.post('/api/chat/send', { convId: this.conv.id, text })
    return result
  }

  async startNew() {
    this.conv = (await this.api.get('/api/chat/current')).conv
    if (this.conv.title) this.conv = (await this.api.post('/api/chat/new')).conv
  }

  close() {
    this.ws.close()
  }
}

export async function until(fn, ms = 8000) {
  const end = Date.now() + ms
  while (Date.now() < end) {
    const v = await fn()
    if (v) return v
    await sleep(60)
  }
  return null
}
