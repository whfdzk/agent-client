import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi } from '@/api/auth'
import { ApiError } from '@/api/http'
import type { User } from '@/api/types'
import { clearSession, readToken, readUser, saveSession } from '@/utils/storage'

export const useSessionStore = defineStore('session', () => {
  // 刷新页面后内存里的东西就没了，所以一上来先从浏览器里读回来
  const token = ref(readToken())
  const user = ref<User | null>(readUser())
  const loggedIn = computed(() => token.value !== '' && user.value !== null)
  const isAdmin = computed(() => user.value?.role === 'admin')

  async function login(username: string, password: string) {
    const result = await authApi.login(username, password)
    if (result.user.role === 'customer') {
      // 账号密码是对的，只是没权限。这个登录已经在后端生效了，顺手退掉它；退不掉也不影响提示
      await authApi.logout(result.token).catch(() => {})
      throw new ApiError('这是顾客账号，请换客服或管理员账号登录', 403)
    }
    token.value = result.token
    user.value = result.user
    saveSession(result.token, result.user)
  }

  /** 只清掉本地的登录信息 */
  function clear() {
    token.value = ''
    user.value = null
    clearSession()
  }

  async function logout() {
    // 后端没回应也要能退出去，所以失败了不管
    await authApi.logout().catch(() => {})
    clear()
  }

  return { token, user, loggedIn, isAdmin, login, logout, clear }
})
