import axios, { AxiosError, type AxiosRequestConfig } from 'axios'
import { readToken } from '@/utils/storage'
import type { ApiEnvelope } from './types'

/** 接口报的错。message 是能直接给人看的中文，页面不用再翻译一遍 */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly code: number,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

/** 要等模型写字，或者要跑一百多道题的接口，15 秒不够，单独放宽 */
export const SLOW: AxiosRequestConfig = { timeout: 120_000 }

const client = axios.create({ timeout: 15_000 })

client.interceptors.request.use((config) => {
  const token = readToken()
  // 调用方自己带了 token 就用它的（登录时检查身份会用到）
  if (token && !config.headers.has('Authorization')) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

// 登录过期时要清掉登录信息、跳到登录页，这些事归路由管。
// 如果在这里直接引用路由，会变成“路由 → 页面 → 接口 → 路由”绕一圈，所以留个口子让 main.ts 来填。
let onSessionEnd: (reason: string) => void = () => {}

export function setSessionEndHandler(handler: (reason: string) => void) {
  onSessionEnd = handler
}

export const endSession = (reason: string) => onSessionEnd(reason)

/** 把各种失败翻成一句人能看懂的话 */
function toApiError(error: AxiosError<Partial<ApiEnvelope<unknown>>>): ApiError {
  const status = error.response?.status
  const serverMsg = error.response?.data?.msg

  if (!status) {
    return error.code === 'ECONNABORTED'
      ? new ApiError('等了很久还没有回应，稍后再试', -1)
      : new ApiError('连不上服务器，检查一下网络', -1)
  }
  if (status === 401) return new ApiError(serverMsg || '登录过期了，请重新登录', 401)
  if (status === 403) return new ApiError(serverMsg || '这个账号没有权限做这件事', 403)
  // 后端没启动时，vite 的转发会回一个空的 500，里面没有 msg，正好用来区分“后端没开”和“后端报错”
  if (status >= 500 && !serverMsg) return new ApiError('后端没有回应，确认它启动了没有', status)
  return new ApiError(serverMsg || `请求失败（${status}）`, status)
}

/** 发请求，剥掉外面那层壳，只把 data 交给页面；code 不是 0 就当失败抛出去 */
async function request<T>(config: AxiosRequestConfig): Promise<T> {
  let envelope: ApiEnvelope<T>
  try {
    envelope = (await client.request<ApiEnvelope<T>>(config)).data
  } catch (raw) {
    const error = toApiError(raw as AxiosError<Partial<ApiEnvelope<unknown>>>)
    // 登录和退出自己会处理报错，不能再触发一次“跳回登录页”。
    // 403 不算登录失效：客服点到管理员的功能，提示一句就行，不该把人踢出去
    if (error.code === 401 && !config.url?.startsWith('/api/auth/')) onSessionEnd(error.message)
    throw error
  }
  if (envelope.code !== 0) throw new ApiError(envelope.msg || '操作没有成功', envelope.code)
  return envelope.data
}

export const http = {
  get: <T>(url: string, params?: object) => request<T>({ method: 'GET', url, params }),
  post: <T>(url: string, data?: object, config?: AxiosRequestConfig) =>
    request<T>({ ...config, method: 'POST', url, data }),
  put: <T>(url: string, data?: object) => request<T>({ method: 'PUT', url, data }),
  delete: <T>(url: string) => request<T>({ method: 'DELETE', url }),
}
