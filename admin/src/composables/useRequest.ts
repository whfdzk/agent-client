import { ref, shallowRef } from 'vue'

export const errorText = (error: unknown) => (error instanceof Error ? error.message : '出了点问题，稍后再试')

/**
 * 取一份数据时，“正在加载、加载失败、拿到数据”三种状态都要管，每个页面都写一遍太啰嗦，收在这里。
 *
 * @example const { data, error, loading, run } = useRequest(() => adminApi.versions())
 */
export function useRequest<T>(fetcher: () => Promise<T>) {
  const data = shallowRef<T>()
  const error = ref('')
  const loading = ref(false)
  let latest = 0

  /** silent：悄悄刷新，不转圈。定时刷新时用，不然页面会一闪一闪 */
  async function run({ silent = false } = {}) {
    // 搜索框打得快时会同时有好几个请求在路上，后发的可能先回来。
    // 给每次请求编个号，只认最后一次的结果，免得旧结果把新结果盖掉。
    const ticket = ++latest
    if (!silent) loading.value = true
    try {
      const result = await fetcher()
      if (ticket !== latest) return
      data.value = result
      error.value = ''
    } catch (e) {
      if (ticket === latest) error.value = errorText(e)
    } finally {
      if (ticket === latest) loading.value = false
    }
  }

  return { data, error, loading, run }
}
