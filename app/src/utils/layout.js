import { ref } from 'vue'

const WIDE = 1000 // 和 uni.scss 里的 $wide 保持一致

const query = window.matchMedia(`(min-width: ${WIDE}px)`)

/** 现在是不是宽屏。窗口拉宽拉窄时会跟着变，页面用到它的地方会自动更新 */
export const wide = ref(query.matches)

query.addEventListener('change', (e) => {
  wide.value = e.matches
})

/**
 * 手机键盘弹出来没有。弹出来时屏幕只剩一半，底部标签先收起来，把地方让给聊天。
 * 浏览器没有直接告诉我们的办法，只能看：正在输入，而且看得见的高度突然矮了一大截。
 */
export const keyboardOpen = ref(false)

const view = window.visualViewport
let tallest = 0
let lastWidth = 0

view?.addEventListener('resize', () => {
  if (view.width !== lastWidth) tallest = 0 // 手机横过来了，重新量
  lastWidth = view.width
  tallest = Math.max(tallest, view.height)
  const typing = /^(INPUT|TEXTAREA)$/.test(document.activeElement?.tagName || '')
  keyboardOpen.value = !wide.value && typing && tallest - view.height > 140
})
if (view) {
  tallest = view.height
  lastWidth = view.width
}
