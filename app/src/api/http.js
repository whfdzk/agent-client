/**
 * 所有 HTTP 请求都从这里走：带上 token、拆开 { code, msg, data } 的壳子、把各种失败统一成 Error。
 * 抛出的 Error，message 都是可以直接给用户看的话。
 */

const SERVER = import.meta.env.VITE_API || 'http://localhost:8080'

// 开发时走 vite 代理，写相对路径就行。打包后默认也走相对路径（页面和后端放在同一个域名下），
// 不在同一个域名就在打包时设 VITE_API
const API_BASE = import.meta.env.DEV ? '' : import.meta.env.VITE_API || ''

/**
 * 长连接的地址。主机名用页面自己的：手机用局域网地址打开页面时，localhost 指的是手机自己。
 * 端口取后端的，不经过 vite。打包后没写 VITE_API，就是和页面放在一起，端口也用页面的。
 */
export function wsUrl(path) {
  const scheme = location.protocol === 'https:' ? 'wss' : 'ws'
  if (!import.meta.env.DEV && !API_BASE) return `${scheme}://${location.host}${path}`
  const port = new URL(SERVER).port
  return `${scheme}://${location.hostname}${port ? `:${port}` : ''}${path}`
}

// 由 store/session.js 和 store/app.js 填进来。http.js 不直接引用它们，避免两个文件互相引用
const auth = { token: () => '', onExpired: () => {} }
export const setAuth = (o) => Object.assign(auth, o)

const fail = (message) => new Error(message)

/** 把一次响应变成 data，或者变成要抛出去的 Error */
function unwrap(status, body, usedToken) {
  if (status === 401) {
    // 带着 token 还说没登录，说明登录过期了；登录接口本身的 401 不算
    if (usedToken) auth.onExpired('登录过期了，请重新登录')
    throw fail(body?.msg || '请重新登录')
  }
  if (status === 403) throw fail(body?.msg || '这个账号不是顾客账号，用不了这里的功能')
  if (status !== 200 || typeof body !== 'object' || body === null) throw fail('服务器没有响应，请稍后再试')
  if (body.code !== 0) throw fail(body.msg || '没有成功，请稍后再试')
  return body.data
}

function request(method, path, data) {
  const token = auth.token()
  return new Promise((resolve, reject) => {
    uni.request({
      url: API_BASE + path,
      method,
      data,
      timeout: 15000,
      header: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      success: (res) => {
        try {
          resolve(unwrap(res.statusCode, res.data, !!token))
        } catch (e) {
          reject(e)
        }
      },
      fail: () => reject(fail('网络不通，请检查后再试')),
    })
  })
}

export const http = {
  get: (path) => request('GET', path),
  post: (path, data = {}) => request('POST', path, data),
}
