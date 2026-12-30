// 人教会它：二十个知识库里没有的问题，客服各答一次，再换三种说法问，AI 自己能答出几成；政策改了以后，还会不会说旧的
// 用法：node 3-learn.mjs
// 回答是本地假模型念的资料原文，所以这里看的是“找不找得到新知识”，不是“说得好不好”
import { admin, clean, each, makeApi, makeCustomers, reindex, run, save, setVersions, table, tokenFor } from './lib.mjs'
import { Customer } from './customer.mjs'
import { changes, lessons } from '../sql/内容/教学.mjs'

const NAMES = ['第一版 人工整理（还没人写）', '第二版 结单自动生成，直接进库', '第三版 审过才进库，旧的作废']
const flat = (s) => s.replace(/\s/g, '')

run(async (info) => {
  const rows = []
  for (const learn of [1, 2, 3]) {
    await clean()
    await reindex()
    await setVersions({ handoff: 3, kb: 3, cost: 1, learn })
    const agent = makeApi(await tokenFor(11, 'agent'))
    const root = await admin()
    const people = await makeCustomers(lessons.length + changes.length + 8)

    // 每个问题由一位顾客问出来，客服处理完，勾“教给 AI”
    const teach = async (lesson, who, replaces) => {
      const c = await Customer.open(await tokenFor(who, 'customer'))
      const first = await c.ask(lesson.question)
      const ticketId = first.kind === 'transfer' ? first.ticketId : (await c.api.post('/api/chat/transfer', { convId: c.conv.id })).ticketId
      await agent.post(`/api/agent/tickets/${ticketId}/take`)
      await agent.post(`/api/agent/convs/${c.conv.id}/send`, { text: lesson.reply })
      const { draftId } = await agent.post(`/api/agent/tickets/${ticketId}/done`, { resolution: lesson.reply, learn: true })
      if (learn === 3) {
        // 管理员审核：标题改成题目里写好的，被替掉的旧文章勾上作废
        const { doc } = await root.get('/api/admin/docs/' + draftId)
        await root.post(`/api/admin/docs/${draftId}/publish`, { title: lesson.title, category: lesson.category, productId: lesson.productId, content: doc.content, replaces })
      }
      c.close()
      return { transferred: first.kind === 'transfer', draftId }
    }
    let i = 0
    const taught = []
    for (const l of lessons) taught.push(await teach(l, people[i++], []))
    for (const l of changes) taught.push(await teach(l, people[i++], [l.oldDocId]))

    // 换三种说法再问
    const askers = []
    for (const id of people.slice(i)) askers.push(await Customer.open(await tokenFor(id, 'customer')))
    const free = [...askers]
    const ask = async (text) => {
      const c = free.pop()
      await c.startNew()
      const r = await c.ask(text)
      if (r.kind === 'transfer') {
        await agent.post(`/api/agent/tickets/${r.ticketId}/take`)
        await agent.post(`/api/agent/tickets/${r.ticketId}/back`)
      }
      free.push(c)
      return r
    }
    const askAll = async (list) => {
      const n = { right: 0, wrong: 0, human: 0 }
      await each(list, askers.length, async ({ v, docId }) => {
        const r = await ask(v)
        if (r.kind !== 'answer') n.human++
        else if (docId && r.citations.some((c) => c.docId === docId)) n.right++
        else n.wrong++
      })
      return n
    }
    const same = await askAll(lessons.map((l, n) => ({ v: l.question, docId: taught[n].draftId })))
    const other = await askAll(lessons.flatMap((l, n) => l.variants.map((v) => ({ v, docId: taught[n].draftId }))))
    let fresh = 0
    let stale = 0
    const changed = changes.flatMap((l) => [l.question, ...l.variants].map((v) => ({ v, l })))
    await each(changed, askers.length, async ({ v, l }) => {
      const r = await ask(v)
      if (r.kind !== 'answer') return
      if (r.citations.some((c) => c.docId === l.oldDocId) || flat(r.text).includes(flat(l.oldWords))) stale++
      else if (flat(r.text).includes(flat(l.newWords))) fresh++
    })
    askers.forEach((c) => c.close())
    rows.push([NAMES[learn - 1], part(same), part(other), other.wrong, other.human, `${stale} / ${changed.length}`, `${fresh} / ${changed.length}`])
    console.log(rows.at(-1), '第一次问就转人工的', taught.slice(0, lessons.length).filter((t) => t.transferred).length, '/', lessons.length)
  }
  save('3-learn', info, `${lessons.length} 个知识库里没有的问题，客服各处理一次；先换个人原话再问一遍，再换 3 种说法各问一遍。另有 ${changes.length} 条政策改了，用新政策教一次，再各问 4 遍。没有调真模型，回答是资料原文。\n\n`
    + table(['做法', '原话再问，AI 用新学的答出来', '换个说法再问，AI 用新学的答出来', '换说法时用错资料', '换说法时转了人工', '政策改了还在说旧的', '说的是新的'], rows))
})

const part = ({ right, wrong, human }) => {
  const all = right + wrong + human
  return `${right} / ${all}（${Math.round((right / all) * 100)}%）`
}
