// 费用和限流：同样一批提问，三版各花多少 token、多少钱，谁被拦了
// 用法：node 4-cost.mjs
// token 是本地估的，单价是示例，没有调真模型。看的是比例，不是绝对数
import { admin, clean, db, each, makeCustomers, one, reindex, round, run, save, setVersions, table, tokenFor } from './lib.mjs'
import { Customer } from './customer.mjs'
import { cases } from '../sql/内容/题库.mjs'

const NAMES = ['第一版 不管', '第二版 每人每天 50 次', '第三版 按 token 记账，换便宜的，用现成答案']
const NORMAL = 20 // 普通顾客，每人问 6 句
const EACH = 6
const REGULAR = 60 // 一位认真的老顾客，一天问了 60 句
const SPAM = 150 // 一个写脚本刷的，来回刷 150 句

run(async (info) => {
  const a = await admin()
  const limit = (await a.get('/api/admin/settings')).find((s) => s.name === 'cost.minuteLimit').value
  // 真实情况是分散在一天里问的，这里几十秒问完，所以把每分钟的次数限制先放开
  await a.put('/api/admin/settings', { name: 'cost.minuteLimit', value: '1000000' })
  try {
    const rows = []
    for (const cost of [1, 2, 3]) {
      await clean()
      await reindex()
      await setVersions({ handoff: 2, kb: 3, learn: 3, cost })
      rows.push(await day(cost))
      console.log(rows.at(-1))
    }
    const base = rows[0][1]
    save('4-cost', info, `同一天里：${NORMAL} 位普通顾客每人问 ${EACH} 句（大家爱问的就那些，会重复），1 位老顾客问 ${REGULAR} 句，1 个脚本刷 ${SPAM} 句。\n`
      + 'token 是本地估的，单价用的是示例（主力每百万输入 4 元、输出 12 元，便宜的 0.5 元、1.5 元），没有调真模型。\n\n'
      + table(['做法', '一共多少 token', '是第一版的', '花了多少元', '用现成答案几次', '用便宜模型几次', '只给资料原文几次', '脚本花掉的 token', '老顾客被拒绝几句'],
        rows.map((r) => [r[0], r[1], Math.round((r[1] / base) * 100) + '%', ...r.slice(2)])))
  } finally {
    await a.put('/api/admin/settings', { name: 'cost.minuteLimit', value: limit })
  }
})

async function day(cost) {
  const questions = cases.filter((c) => c.set === 'test' && c.kind === 'answer').map((c) => c.question)
  const popular = questions.slice(0, 15)
  let seed = 7
  const rand = () => ((seed = (seed * 1103515245 + 12345) % 2147483648), seed / 2147483648)
  const ids = await makeCustomers(NORMAL + 2)
  const [regular, spam] = ids.slice(NORMAL)
  const plan = ids.slice(0, NORMAL).map((id) => ({ id, list: Array.from({ length: EACH }, () => (rand() < 0.6 ? popular[Math.floor(rand() * popular.length)] : questions[Math.floor(rand() * questions.length)])) }))
  plan.push({ id: regular, list: Array.from({ length: REGULAR }, (_, i) => questions[(i + 20) % questions.length]) })
  // 脚本每句后面加个编号，看着都不一样，想绕过现成答案
  plan.push({ id: spam, list: Array.from({ length: SPAM }, (_, i) => questions[i % 5] + ' 第' + i + '次') })

  let refused = 0
  let excerpts = 0
  await each(plan, plan.length, async ({ id, list }) => {
    const c = await Customer.open(await tokenFor(id, 'customer'))
    for (const q of list) {
      await c.startNew()
      const r = await c.ask(q)
      if (r.kind === 'blocked' && id === regular) refused++
      if (r.kind === 'answer' && r.text.startsWith('今天聊得有点多')) excerpts++
      if (r.kind === 'transfer') await db().query("UPDATE kf_conversation SET status = 'closed' WHERE id = ?", [c.conv.id])
    }
    c.close()
  })
  const sum = await one(`SELECT COALESCE(SUM(prompt_tokens + completion_tokens), 0) AS tokens, COALESCE(SUM(cost), 0) AS cost, COALESCE(SUM(tier = 'cache'), 0) AS cached,
    COALESCE(SUM(tier = 'cheap'), 0) AS cheap FROM kf_usage WHERE user_id >= 900000 AND purpose = 'answer'`)
  const spent = await one('SELECT COALESCE(SUM(prompt_tokens + completion_tokens), 0) AS n FROM kf_usage WHERE user_id = ?', [spam])
  return [NAMES[cost - 1], Number(sum.tokens), round(Number(sum.cost) / 1e6, 4), Number(sum.cached), Number(sum.cheap), excerpts, Number(spent.n), refused]
}
