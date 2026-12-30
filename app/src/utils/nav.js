/** 页面之间怎么跳，都写在这里 */

const url = (name, query = '') => `/pages/${name}/${name}${query}`

const here = () => getCurrentPages().at(-1)?.route || ''

/** 左边一条和底部标签：前面的页面都不要了，从头开始 */
export const goTab = (name) => uni.reLaunch({ url: url(name) })

export const goChat = () => goTab('chat')

/** 看以前的某一次对话。已经在看另一次了就直接换掉，不然返回要按很多下 */
export function openConv(id) {
  const to = { url: url('chat', `?conv=${id}`) }
  if (here() === 'pages/chat/chat') uni.redirectTo(to)
  else uni.navigateTo(to)
}

export const openTicket = (id) => uni.navigateTo({ url: url('ticket', `?id=${id}`) })
export const openOrders = () => uni.navigateTo({ url: url('orders') })
export const openHistory = () => uni.navigateTo({ url: url('history') })
export const goLogin = () => uni.reLaunch({ url: url('login') })

/** 返回上一页。刷新过页面的话前面没有页面了，就回到指定的标签 */
export function goBack(home = 'chat') {
  if (getCurrentPages().length > 1) uni.navigateBack()
  else goTab(home)
}
