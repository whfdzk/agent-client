import { onHide, onShow, onUnload } from '@dcloudio/uni-app'
import { session } from '../store/session'

/**
 * 页面真正被看到时调 start，真正离开时调 stop。
 * 不能直接用 onHide：在 H5 里，切到别的浏览器标签页也会触发它，要把这种情况挑出来不管。
 */
export function usePageActive(start, stop = () => {}) {
  let active = false

  const leave = () => {
    if (!active) return
    active = false
    stop()
  }

  onShow(() => {
    if (active || !session.token) return
    active = true
    start()
  })
  onHide(() => {
    if (document.visibilityState !== 'hidden') leave()
  })
  onUnload(leave)
}
