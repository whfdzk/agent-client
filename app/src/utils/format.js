const DAY = 24 * 60 * 60 * 1000
const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const two = (n) => String(n).padStart(2, '0')

export const clock = (at) => {
  const d = new Date(at)
  return `${two(d.getHours())}:${two(d.getMinutes())}`
}

/** 今天、昨天、周几、几月几日。按自然日算，不是按过了多少小时算 */
function dayName(at) {
  const d = new Date(at)
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime()
  const monthDay = `${d.getMonth() + 1}月${d.getDate()}日`
  if (at >= today + 2 * DAY) return monthDay
  if (at >= today + DAY) return '明天'
  if (at >= today) return '今天'
  if (at >= today - DAY) return '昨天'
  if (at >= today - 6 * DAY) return WEEK[d.getDay()]
  return d.getFullYear() === now.getFullYear() ? monthDay : `${d.getFullYear()}年${monthDay}`
}

/** 列表右边的时间：今天只显示几点，别的日子只显示哪天 */
export const shortTime = (at) => {
  if (!at) return ''
  const day = dayName(at)
  return day === '今天' ? clock(at) : day
}

/** 哪天几点都要写清楚的地方：聊天里的时间、工单进度 */
export const fullTime = (at) => (at ? `${dayName(at)} ${clock(at)}` : '')

export const money = (n) => `¥${Number(n || 0).toFixed(2)}`
