/** 知识库原文：拆成小节，找到 AI 引用的是哪一节、哪几句 */

// 比较时不看空格和标点，原文排版稍有不同也能对上
const plain = (s) => (s || '').replace(/[\s\p{P}\p{S}]/gu, '')

/** 原文里“## ”开头的一行是小节标题，拆小节的办法和后端切块时一样 */
export function splitSections(content) {
  const sections = [{ title: '', lines: [] }]
  for (const line of (content || '').split('\n')) {
    if (line.startsWith('## ')) sections.push({ title: line.slice(3).trim(), lines: [] })
    else if (line.trim()) sections.at(-1).lines.push(line.trim())
  }
  return sections.filter((s) => s.title || s.lines.length)
}

/** 引用的是第几节。先按标题找；标题对不上（文章后来改过）再按那段原文找。都没有就是 -1 */
export function findSection(sections, cite) {
  const byTitle = sections.findIndex((s) => s.title === (cite.section || ''))
  if (byTitle >= 0) return byTitle
  const start = plain(cite.snippet).slice(0, 14)
  return start ? sections.findIndex((s) => plain(s.lines.join('')).includes(start)) : -1
}

/** 一行拆成一句一句，标出哪些句子在 AI 看到的那段原文里 */
export function markSentences(line, snippet) {
  const seen = plain(snippet)
  const tail = seen.slice(-10) // 那段原文可能在一句话中间截断了，最后半句也算
  return line
    .split(/(?<=[。！？；])/)
    .filter(Boolean)
    .map((text) => {
      const s = plain(text)
      const hit = s.length > 3 && (seen.includes(s) || (tail.length > 5 && s.includes(tail)))
      return { text, hit }
    })
}
