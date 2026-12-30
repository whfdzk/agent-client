/** 以前的咨询 */
import { computed, reactive } from 'vue'
import { api } from '../api'

export const history = reactive({ list: [], loading: false, loaded: false, error: '' })

/** 点了“新的咨询”却一句没说的，不用列出来 */
export const pastConvs = computed(() => history.list.filter((c) => c.title || c.lastText))

export async function loadHistory() {
  if (history.loading) return
  history.loading = true
  history.error = ''
  try {
    history.list = await api.history()
    history.loaded = true
  } catch (e) {
    history.error = e.message
  } finally {
    history.loading = false
  }
}

export const resetHistory = () => Object.assign(history, { list: [], loaded: false, error: '' })
