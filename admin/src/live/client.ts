import { ref } from 'vue'
import type { LiveEvents } from './events'

type EventName = keyof LiveEvents
type Handler = (event: never) => void

const MAX_WAIT = 15_000

/** connecting 第一次在连，online 连着，offline 断了、正在重连 */
export const liveStatus = ref<'connecting' | 'online' | 'offline'>('connecting')

const handlers = new Map<string, Set<Handler>>()

let socket: WebSocket | undefined
let token = ''
let failures = 0
let retryTimer: number | undefined
let heartbeatTimer: number | undefined
let lastHeard = 0

/** 听某一种消息，返回一个函数，不想听了就调它 */
export function onLive<K extends EventName>(name: K, handler: (event: LiveEvents[K]) => void) {
  const group = handlers.get(name) ?? new Set()
  handlers.set(name, group)
  group.add(handler as Handler)
  return () => void group.delete(handler as Handler)
}

function emit(name: string, event: unknown) {
  handlers.get(name)?.forEach((handler) => handler(event as never))
}

function socketUrl() {
  const url = new URL('/ws', (import.meta.env.VITE_API as string | undefined) || 'http://localhost:8080')
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
  return url.href
}

const sendFrame = (frame: object) => {
  if (socket?.readyState === WebSocket.OPEN) socket.send(JSON.stringify(frame))
}

/**
 * 隔一会儿说一声“我还在”。
 * 网线拔了、电脑睡着了这类断开，浏览器自己可能很久都不知道，所以还要看对面多久没出声了。
 */
function startHeartbeat(seconds: number) {
  window.clearInterval(heartbeatTimer)
  heartbeatTimer = window.setInterval(() => {
    if (Date.now() - lastHeard > seconds * 2500) socket?.close()
    else sendFrame({ t: 'ping' })
  }, seconds * 1000)
}

function open() {
  const current = new WebSocket(socketUrl())
  socket = current

  current.onopen = () => {
    lastHeard = Date.now()
    // 登录信息放在第一帧里，不拼在地址上：地址会被写进各种日志
    sendFrame({ t: 'auth', token })
  }

  current.onmessage = ({ data }) => {
    lastHeard = Date.now()
    const frame = JSON.parse(data as string) as { t: string; heartbeatSeconds?: number }
    if (frame.t === 'ready') {
      failures = 0
      liveStatus.value = 'online'
      startHeartbeat(frame.heartbeatSeconds || 20)
    }
    // 这两种重连也没用，先把自己关好，再告诉外面
    if (frame.t === 'auth-fail' || frame.t === 'kicked') closeLive()
    emit(frame.t, frame)
  }

  current.onclose = () => {
    // 已经换成新的一条，或者是我们自己关的，就不用重连
    if (socket !== current) return
    window.clearInterval(heartbeatTimer)
    liveStatus.value = 'offline'
    scheduleRetry()
  }
}

/**
 * 1、2、4……秒翻倍，最多 15 秒，再乘一个 0 到 1 的随机数。
 * 后端重启时所有人会同时断开，不加随机数大家又会同一秒一起连上来，刚起来就被挤垮。
 */
function scheduleRetry() {
  const wait = Math.min(MAX_WAIT, 1000 * 2 ** failures) * Math.random()
  failures += 1
  retryTimer = window.setTimeout(open, wait)
}

export function openLive(loginToken: string) {
  closeLive()
  token = loginToken
  failures = 0
  liveStatus.value = 'connecting'
  open()
}

export function closeLive() {
  window.clearTimeout(retryTimer)
  window.clearInterval(heartbeatTimer)
  const old = socket
  socket = undefined // 先置空，onclose 里就知道是我们自己关的
  old?.close()
}
