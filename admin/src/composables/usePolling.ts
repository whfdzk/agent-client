import { onBeforeUnmount, onMounted } from 'vue'

/**
 * 进页面先执行一次，之后每隔 interval 毫秒再执行一次，离开页面自动停。
 *
 * 没有用 setInterval：它不管上一次有没有做完，到点就再来一次，后端一慢请求就越堆越多。
 * 这里是等上一次做完，再开始数下一个间隔。
 */
export function usePolling(task: () => Promise<unknown>, interval: number) {
  let timer: number | undefined
  let stopped = false

  async function loop() {
    // 标签页切到后台时跳过，没人看就不必一直问后端
    if (!document.hidden) await task().catch(() => {})
    // 等结果的这段时间里可能已经离开页面了，这时不能再约下一次
    if (!stopped) timer = window.setTimeout(loop, interval)
  }

  // 切回来时马上刷新一次，不让人看着旧数字干等
  function onVisible() {
    if (document.hidden) return
    void task().catch(() => {})
  }

  onMounted(() => {
    void loop()
    document.addEventListener('visibilitychange', onVisible)
  })

  onBeforeUnmount(() => {
    stopped = true
    window.clearTimeout(timer)
    document.removeEventListener('visibilitychange', onVisible)
  })
}
