import type { User } from '@/api/types'

// 浏览器里存的东西都从这个文件进出，键名只写一次。

/**
 * 地址里带 ?u=随便什么 时，这个标签页单独记一份登录信息。
 * 这样一个浏览器里能一个标签登客服、一个标签登管理员，互不顶掉，演示抢单时要用。
 *
 * 点几下菜单地址里的 ?u= 就没了，所以第一次看到就记进 sessionStorage：
 * 它跟着标签页走，刷新还在，别的标签页看不到。
 */
function readTabName() {
  const fromUrl = new URLSearchParams(location.search).get('u')
  if (fromUrl !== null) sessionStorage.setItem('xunda-tab', fromUrl)
  return sessionStorage.getItem('xunda-tab') ?? ''
}

const tabName = readTabName()
const key = (name: string) => `xunda-${name}${tabName ? `:${tabName}` : ''}`

const TOKEN_KEY = key('token')
const USER_KEY = key('user')
const SOUND_KEY = key('sound')

export const readToken = () => localStorage.getItem(TOKEN_KEY) ?? ''

export function readUser(): User | null {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) ?? 'null') as User | null
  } catch {
    // 存的内容被改坏了，当没登录处理
    return null
  }
}

export function saveSession(token: string, user: User) {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

/** 提示音开没开。从来没设过就返回 null，由页面决定默认值 */
export function readSound(): boolean | null {
  const saved = localStorage.getItem(SOUND_KEY)
  return saved === null ? null : saved === 'on'
}

export const saveSound = (on: boolean) => localStorage.setItem(SOUND_KEY, on ? 'on' : 'off')
