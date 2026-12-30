const pad = (n: number) => String(n).padStart(2, '0')

/** 1234567 → 1,234,567 */
export const formatNumber = (n: number | null | undefined) =>
  n == null ? '—' : n.toLocaleString('zh-CN', { maximumFractionDigits: 1 })

/** 0.8231 → 82.3%。没有数据时后端给 null，写成 0% 会让人误会，所以写横线 */
export const formatRate = (n: number | null | undefined) =>
  n == null ? '—' : `${(n * 100).toFixed(1).replace(/\.0$/, '')}%`

/**
 * 金额要留几位小数。便宜的模型答一句只要几厘钱，都按两位小数写就全成了 0.00。
 * 一张表里的金额要用同一个位数，小数点才对得齐，所以按整列里最大的那个来定。
 */
export function moneyDigits(...values: number[]) {
  const max = Math.max(0, ...values.map(Math.abs))
  if (max === 0 || max >= 10) return 2
  if (max >= 0.1) return 4
  return 6
}

/** 0.00342 → ¥0.003420 */
export const formatMoney = (n: number, digits = moneyDigits(n)) => `¥${n.toFixed(digits)}`

/** 时间戳 → 14:05 */
export function formatClock(at: number) {
  const d = new Date(at)
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 时间戳 → 12-25 14:05，今天的只写 14:05 */
export function formatTime(at: number | null | undefined) {
  if (!at) return '—'
  const d = new Date(at)
  if (d.toDateString() === new Date().toDateString()) return formatClock(at)
  const day = `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${formatClock(at)}`
  return d.getFullYear() === new Date().getFullYear() ? day : `${d.getFullYear()}-${day}`
}

/** 过去了多久：35 秒、12 分钟、3 小时 20 分、2 天 */
export function formatDuration(ms: number) {
  // 浏览器和服务器的钟可能差几秒，算出负数就当 0
  const seconds = Math.max(0, Math.floor(ms / 1000))
  if (seconds < 60) return `${seconds} 秒`
  const minutes = Math.floor(seconds / 60)
  if (minutes < 60) return `${minutes} 分钟`
  const hours = Math.floor(minutes / 60)
  if (hours >= 48) return `${Math.floor(hours / 24)} 天`
  return minutes % 60 ? `${hours} 小时 ${minutes % 60} 分` : `${hours} 小时`
}

/** 2026-12-25 → 12-25，图表的横轴用 */
export const shortDay = (day: string) => day.slice(-5)
