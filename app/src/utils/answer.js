/**
 * 把 AI 的回答拆成一行一行、一段一段的数据，页面照着画。
 * 不能把回答拼成 HTML 直接塞进页面：里面要是混进了一段脚本，浏览器会当真去执行。
 */

const PIECES = /(\*\*[^*\n]+\*\*|\[\d{1,2}\])/

/** 一行拆成几段：普通文字、加粗的文字、角标 */
function splitLine(line, cites) {
  return line
    .split(PIECES)
    .filter(Boolean)
    .map((s) => {
      const n = /^\[(\d{1,2})\]$/.exec(s)?.[1]
      // 出处还没到（正在出字）时 cites 是空的，先画一个不能点的角标
      if (n) return { n: Number(n), cite: cites.find((c) => c.n === Number(n)) || null }
      if (/^\*\*.+\*\*$/.test(s)) return { text: s.slice(2, -2), bold: true }
      return { text: s }
    })
}

/** @returns {{ mark: string, parts: object[] }[]} mark 是行首的序号或圆点，普通的一行是空的 */
export function splitAnswer(text, cites = []) {
  return (text || '')
    .split('\n')
    .filter((line) => line.trim())
    .map((line) => {
      const [, mark, rest] = /^\s*(\d{1,2}[.、)]|[-•]|\*(?!\*))\s*(?=\D)(.+)$/.exec(line) || []
      return mark
        ? { mark: /\d/.test(mark) ? mark : '•', parts: splitLine(rest.trim(), cites) }
        : { mark: '', parts: splitLine(line.trim(), cites) }
    })
}

/** 字是一段段来的，末尾可能正好停在半个角标上，例如“[1”。先藏起来，不然会闪一下 */
export const hideHalfMark = (text) => text.replace(/\[\d{0,2}$|\*{1,2}$/, '')
