import { onBeforeUnmount, onMounted, ref } from 'vue'

/** 一个每秒走一下的钟，“等了多久、还剩多久”跟着它变 */
export function useNow() {
  const now = ref(Date.now())
  let timer: number | undefined
  onMounted(() => {
    timer = window.setInterval(() => (now.value = Date.now()), 1000)
  })
  onBeforeUnmount(() => window.clearInterval(timer))
  return now
}
