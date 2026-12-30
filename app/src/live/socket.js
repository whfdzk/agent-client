/**
 * 和服务器的长连接，整个应用只有一条。
 * 只管三件事：连上并报到、定时心跳、断了自动重连。收到的帧按类型分给订阅的人。
 *
 *   socket.on('msg', (frame) => {})   // 订阅一种帧
 *   socket.connect(token)
 */
import { reactive } from 'vue'
import { wsUrl } from '../api/http'

const MAX_WAIT = 15000

// status：off 没在连 / connecting 第一次连 / online 连着 / offline 断了正在重连
export const conn = reactive({ status: 'off' })

const handlers = {}
const timers = { beat: null, retry: null }
let ws = null
let token = ''
let tries = 0
let lastHeard = 0
let waiters = [] // 在等连接就绪的人

const emit = (type, frame) => handlers[type]?.forEach((fn) => fn(frame))

function send(frame) {
  if (ws?.readyState === WebSocket.OPEN) ws.send(JSON.stringify(frame))
}

function open() {
  const mine = new WebSocket(wsUrl('/ws'))
  ws = mine
  mine.onopen = () => send({ t: 'auth', token })
  // 换了新连接以后，旧连接迟到的消息一律不理
  mine.onmessage = (e) => mine === ws && receive(JSON.parse(e.data))
  // 连不上时浏览器会先后触发 error 和 close，只看 close 就够了
  mine.onclose = () => mine === ws && lost()
}

function receive(frame) {
  lastHeard = Date.now()
  if (frame.t === 'ready') onReady(frame)
  emit(frame.t, frame)
}

function onReady(frame) {
  tries = 0
  conn.status = 'online'
  const every = (frame.heartbeatSeconds || 20) * 1000
  clearInterval(timers.beat)
  timers.beat = setInterval(() => {
    // 网线拔了、手机进了电梯，浏览器并不会告诉我们断了。太久没有任何消息就当它断了
    if (Date.now() - lastHeard > every * 2.5) return dropAndRetry()
    send({ t: 'ping' })
  }, every)
  letGo()
}

function letGo() {
  waiters.forEach((go) => go())
  waiters = []
}

/** 真断网时 close 事件可能要等很久才来，所以先当它断了，再去关 */
function dropAndRetry() {
  const old = ws
  lost()
  old?.close()
}

function lost() {
  clearInterval(timers.beat)
  ws = null
  conn.status = 'offline'
  emit('lost')
  // 1、2、4……秒翻倍，再乘一个随机数。服务器重启时很多人一起断线，随机数能把重连错开，不会又把它压垮
  const wait = Math.min(MAX_WAIT, 1000 * 2 ** tries++) * Math.random()
  clearTimeout(timers.retry)
  timers.retry = setTimeout(open, wait)
}

/** 网络恢复、切回这个标签页时，不用干等下一次重连 */
function wake() {
  if (document.visibilityState !== 'visible' || conn.status !== 'offline' || ws) return
  clearTimeout(timers.retry)
  open()
}

/**
 * 等连接就绪，最多等 ms 毫秒。
 * AI 的回答是从长连接过来的，没就绪就提问，开头的几段字会收不到。
 */
function whenReady(ms) {
  if (conn.status === 'online') return Promise.resolve()
  return new Promise((resolve) => {
    waiters.push(resolve)
    setTimeout(resolve, ms)
  })
}

function connect(newToken) {
  close()
  token = newToken
  tries = 0
  conn.status = 'connecting'
  window.addEventListener('online', wake)
  document.addEventListener('visibilitychange', wake)
  open()
}

function close() {
  clearInterval(timers.beat)
  clearTimeout(timers.retry)
  window.removeEventListener('online', wake)
  document.removeEventListener('visibilitychange', wake)
  const old = ws
  ws = null // 先清掉，下面 close 触发的 onclose 就不会再去重连
  old?.close()
  conn.status = 'off'
  letGo()
}

export const socket = {
  connect,
  close,
  whenReady,
  on: (type, handler) => (handlers[type] ||= []).push(handler),
}
