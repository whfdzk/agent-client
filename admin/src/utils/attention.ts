// 客服常常切去别的标签页，这里管两件事：浏览器标签上的标题，和标签上的小图标。

const PRODUCT = '迅答'

let pageTitle = PRODUCT
let waiting = 0
let flashText = ''
let timer: number | undefined

const calmTitle = () => (waiting ? `(${waiting}) ${pageTitle}` : pageTitle)

function setIcon(alert: boolean) {
  const link = document.querySelector<HTMLLinkElement>('#favicon')
  if (link) link.href = alert ? '/favicon-alert.svg' : '/favicon.svg'
}

function stopFlash() {
  window.clearInterval(timer)
  timer = undefined
  flashText = ''
  document.title = calmTitle()
}

/** 换页面时调用 */
export function setPageTitle(title?: string) {
  pageTitle = title ? `${title} · ${PRODUCT}` : PRODUCT
  if (!flashText) document.title = calmTitle()
}

/** 等人接的工单有几张，写在标题最前面，图标上点一个红点 */
export function setWaitingCount(count: number) {
  waiting = count
  setIcon(count > 0)
  if (!flashText) document.title = calmTitle()
}

/** 标题来回闪，直到人切回这个标签页。人就在这页上时不用闪 */
export function flashTitle(text: string) {
  if (!document.hidden) return
  flashText = text
  if (timer) return
  let on = false
  timer = window.setInterval(() => {
    on = !on
    document.title = on ? flashText : calmTitle()
  }, 1000)
}

document.addEventListener('visibilitychange', () => {
  if (!document.hidden && flashText) stopFlash()
})
