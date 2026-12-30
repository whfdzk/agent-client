import { onBeforeUnmount, onMounted, watch } from 'vue'

/**
 * 手机上按系统的“返回”，应该先收起盖在上面的那一层（例如正在看的原文），而不是离开页面。
 * 浏览器不知道有这么一层，所以打开时自己往浏览历史里垫一条，
 * 按返回时先消耗掉垫的这条，我们再把那一层关上。
 *
 * @param {() => boolean} isOpen  现在是不是盖着一层
 * @param {() => void} close      按了返回要做什么
 */
export function useBackToClose(isOpen, close) {
  let padded = false

  watch(isOpen, (open) => {
    if (open && !padded) {
      // 路由要用的数据都在 history.state 里，原样带上，地址也不变
      history.pushState(history.state, '')
      padded = true
    } else if (!open && padded) {
      // 用别的方式关掉的（点了叉、窗口拉宽了），把垫的那条也收回来
      padded = false
      history.back()
    }
  })

  const onPop = () => {
    if (!padded) return
    padded = false
    close()
  }
  onMounted(() => window.addEventListener('popstate', onPop))
  onBeforeUnmount(() => window.removeEventListener('popstate', onPop))
}
