import { http } from './http'
import type { ClientConfig, LoginResult } from './types'

export const authApi = {
  login: (username: string, password: string) =>
    http.post<LoginResult>('/api/auth/login', { username, password }),

  /** 不传 token 就是退出当前登录的账号 */
  logout: (token?: string) =>
    http.post<void>(
      '/api/auth/logout',
      undefined,
      token ? { headers: { Authorization: `Bearer ${token}` } } : undefined,
    ),

  clientConfig: () => http.get<ClientConfig>('/api/client-config'),
}
