// 知识库问答：一百二十道题，三版搜索各能找到几道的出处，每道要塞给模型多少字
// 用法：node 1-kb.mjs
// 只测搜索，不调模型。向量是本地用字词算的，换成真的向量模型，数字会不一样
import { admin, run, save, table } from './lib.mjs'

const NAMES = ['第一版 整篇塞进去', '第二版 切块按向量搜', '第三版 两路搜再排序，附出处']

run(async (info) => {
  const a = await admin()
  const rows = []
  let answerable = 0
  for (const kb of [1, 2, 3]) {
    const r = await a.post('/api/admin/eval/run', { set: 'test', kb, handoff: 3 })
    answerable = r.answerable
    const top1 = r.found1 === null ? '没有排名' : `${r.found1}（${pct(r.found1, r.answerable)}）`
    rows.push([NAMES[kb - 1], top1, `${r.found3}（${pct(r.found3, r.answerable)}）`, r.cited, r.avgTokens])
    console.log(rows.at(-1))
  }
  save('1-kb', info, `正式测的题 120 道，其中 ${answerable} 道知识库里有答案。向量用的是本地字词向量，没有调真模型。\n\n`
    + table(['做法', '正确的文章排第一', '排前三（第一版是：塞得进去）', '能给出出处', '平均每题给模型多少 token'], rows))
})

const pct = (n, all) => Math.round((n / all) * 100) + '%'
