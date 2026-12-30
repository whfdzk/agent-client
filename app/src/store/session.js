/** 登录信息：我是谁、token 是什么。刷新页面后从本地存储恢复 */
import { reactive } from 'vue'
import { api } from '../api'
import { setAuth } from '../api/http'
import { storage } from '../utils/storage'

const saved = storage.get('session') || {}

export const session = reactive({
  token: saved.token || '',
  user: saved.user || null,
  notice: '', // 登录过期、账号停用的原因，显示在登录页
})

async function enter(request, form) {
  const { token, user } = await request(form)
  // 客服和管理员有自己的后台，进了这里什么接口都调不通，不如当场说清楚
  if (user.role !== 'customer') throw new Error('这是客服或管理员的账号，请到管理端登录')
  Object.assign(session, { token, user, notice: '' })
  storage.set('session', { token, user })
}

export const login = (form) => enter(api.login, form)
export const register = (form) => enter(api.register, form)

export function clearSession(notice = '') {
  Object.assign(session, { token: '', user: null, notice })
  storage.remove('session')
}

setAuth({ token: () => session.token })
