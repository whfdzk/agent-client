export interface Section {
  title: string
  text: string
}

/**
 * 按 ## 小标题把文章分成几块，和后端切块的办法一样，这里只用来预览。
 * 第一个小标题前面如果有字，单独算一块，标题是空的。
 */
export function splitSections(content: string): Section[] {
  const sections: Section[] = [{ title: '', text: '' }]
  for (const line of content.split(/\r?\n/)) {
    if (line.startsWith('## ')) sections.push({ title: line.slice(3).trim(), text: '' })
    else sections[sections.length - 1].text += `${line}\n`
  }
  return sections
    .map((s) => ({ ...s, text: s.text.trim() }))
    // 空的块没有东西可搜，后端也不会存
    .filter((s) => s.title || s.text)
}
