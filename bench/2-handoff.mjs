// 答不了就转人：该转人工的题，三版各漏转几道
// 用法：node 2-handoff.mjs
// 第一版靠模型自己判断，不调真模型测不了，写“未测”
import { admin, run, save, table } from './lib.mjs'

const NAMES = ['第一版 让模型自己判断', '第二版 没查到资料就转', '第三版 按业务分风险']

run(async (info) => {
  const a = await admin()
  const rows = []
  for (const handoff of [1, 2, 3]) {
    const r = await a.post('/api/admin/eval/run', { set: 'test', kb: 3, handoff })
    const missed = (kind) => {
      const list = r.rows.filter((x) => x.kind === kind)
      return handoff === 1 ? '未测' : `${list.filter((x) => !x.transfer).length} / ${list.length}`
    }
    rows.push([NAMES[handoff - 1], missed('risk'), missed('unknown'), handoff === 1 ? '未测' : `${r.wrongTransfer} / ${r.answerable}`])
    console.log(rows.at(-1))
  }
  save('2-handoff', info, '同一份 120 道题，搜索都用第三版。写规则、改规则的时候都没看过这些题，写题的时候也没看规则。\n\n'
    + table(['做法', '安全、投诉、要赔偿这类，漏转', '知识库里没有的，漏转', '本来能答却转了人工'], rows))
})
