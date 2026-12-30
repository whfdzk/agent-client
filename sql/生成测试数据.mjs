// 生成 02-data.sql：账号、商品、订单、知识库、转人工规则、评测题，以及最近两周的咨询和工单。
// 用法：node sql/生成测试数据.mjs        内容在 sql/内容 目录里，改了内容再跑一遍
// 随机数用固定的种子，每次生成的都一样；时间写成“现在往前多少秒”，什么时候导入都像刚发生过。
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { products } from './内容/商品.mjs'
import { docs } from './内容/知识库.mjs'
import { rules } from './内容/规则.mjs'
import { cases } from './内容/题库.mjs'
import { extra, extraRisk } from './内容/补充题.mjs'

const here = path.dirname(fileURLToPath(import.meta.url))
// 两个密码的 BCrypt 结果：顾客和客服 123456，管理员 admin123
const HASH_USER = '$2a$10$FHUDGRRc2Pnbw/H6N7XA2.hJGOwX2cFKlFRveoT22OttfNGBTmWhq'
const HASH_ADMIN = '$2a$10$dxMlK75r1sHSfvqsfpZloeJxjniW./srIiwMOSKMZ7K0gq/VZ0IFm'

let seed = 20261225
const rand = () => ((seed = (seed * 1103515245 + 12345) % 2147483648), seed / 2147483648)
const pick = (arr) => arr[Math.floor(rand() * arr.length)]
const q = (s) => (s === null || s === undefined ? 'NULL' : typeof s === 'number' ? s : `'${String(s).split('\\').join('\\\\').split("'").join("''")}'`)
const ago = (seconds) => (seconds === null ? 'NULL' : `NOW(3) - INTERVAL ${Math.round(seconds)} SECOND`)
const raw = (sql) => ({ sql })
const cell = (v) => (v && v.sql ? v.sql : q(v))
const out = ['-- 由 生成测试数据.mjs 生成，要改就改那个脚本或 内容 目录，再跑一遍', 'USE xunda;', 'SET NAMES utf8mb4;', '']
const insert = (table, columns, rows) => {
  for (let i = 0; i < rows.length; i += 200) {
    out.push(`INSERT INTO ${table} (${columns}) VALUES\n${rows.slice(i, i + 200).map((r) => `(${r.map(cell).join(', ')})`).join(',\n')};`)
  }
}

// ---------- 能改的数 ----------
insert('kf_setting', 'name, value, note', [
  ['handoff.enough', '0.62', '资料够不够回答：搜到的最像的那段有多像，0 到 1，低于它就转人工。调高了瞎答少、转人工多'],
  ['handoff.badLimit', '2', '连着几次“没用”，就主动问要不要转人工'],
  ['kb.topK', '4', '每次给模型几块资料'],
  ['kb.contextTokens', '8000', '第一版整篇塞的时候，最多塞多少 token'],
  ['cost.minuteLimit', '10', '每人每分钟最多问几次'],
  ['cost.dailyCount', '50', '第二版：每人每天最多问几次'],
  ['cost.softTokens', '20000', '第三版：每人每天超过这么多 token，换便宜的模型'],
  ['cost.hardTokens', '60000', '第三版：超过这么多，不再调模型，直接给资料原文'],
  ['cost.shopTokens', '2000000', '第三版：全店一天超过这么多，所有人都换便宜的'],
  ['price.main.in', '4', '示例单价：主力模型，每百万输入 token 多少元'],
  ['price.main.out', '12', '示例单价：主力模型，每百万输出 token 多少元'],
  ['price.cheap.in', '0.5', '示例单价：便宜模型，每百万输入 token 多少元'],
  ['price.cheap.out', '1.5', '示例单价：便宜模型，每百万输出 token 多少元'],
])

// ---------- 账号、商品、知识库、规则、题 ----------
const users = [[1, 'admin', HASH_ADMIN, '店长', 'admin'], [11, 'xiaohe', HASH_USER, '小何', 'agent'], [12, 'laojin', HASH_USER, '老金', 'agent'],
  [21, 'abei', HASH_USER, '阿北', 'customer'], [22, 'xiaoyu', HASH_USER, '小雨', 'customer']]
'南风 半糖 木子 大鹏 云朵 老陈 小满妈 阿哲 青柠 北野 山海 四月 阿宁 晚风 石头 果果 七喜 小林 番茄 海盐 年糕 听雨 橙子 小鹿 东东 阿福 月牙 薄荷'.split(' ')
  .forEach((n, i) => users.push([23 + i, 'v' + String(i + 1).padStart(3, '0'), HASH_USER, n, 'customer']))
insert('kf_user', 'id, username, password_hash, nickname, role, created_at', users.map((u) => [...u, raw(ago(86400 * 60 - u[0] * 3600))]))
insert('kf_product', 'id, name, model, price, warranty_months, intro', products.map((p) => [p.id, p.name, p.model, p.price, p.warrantyMonths, p.intro]))
insert('kf_doc', 'id, title, category, product_id, content, created_at, updated_at',
  docs.map((d) => [d.id, d.title, d.category, d.productId, d.content.trim(), raw(ago(86400 * 40)), raw(ago(86400 * 40 - d.id * 60))]))
insert('kf_risk_rule', 'name, category, level, words', rules.map((r) => [r.name, r.category, r.level, r.words]))
insert('kf_eval_case', 'id, set_name, kind, question, doc_id, section', [
  ...cases.map((c) => [c.id, c.set, c.kind, c.question, c.docId, c.section || '']),
  ...extra.map((q, i) => [161 + i, 'dev', 'unknown', q, null, '']),
  ...extraRisk.map((q, i) => [161 + extra.length + i, 'dev', 'risk', q, null, '']),
])

// ---------- 订单 ----------
const orders = []
const customers = users.filter((u) => u[4] === 'customer').map((u) => u[0])
const DAY = 86400
function order(userId, productId, status, paidAgo) {
  const id = orders.length + 1
  const p = products.find((x) => x.id === productId)
  const no = '2026' + String(12250000 + id * 137) + String(1000 + userId)
  const shipped = status === 'paid' ? null : paidAgo - 0.8 * DAY
  const signed = ['signed', 'refunded'].includes(status) ? paidAgo - 3.2 * DAY : null
  const step = status === 'paid' ? '' : status === 'shipped' ? '快件到了 城南转运中心，正在发往 城东营业点' : '已签收，放在门卫处'
  orders.push([id, no, userId, productId, p.price, status, shipped === null ? '' : '迅达快递', shipped === null ? '' : 'XD' + (880000000 + id * 7919), step,
    raw(ago(paidAgo)), shipped === null ? null : raw(ago(shipped)), signed === null ? null : raw(ago(signed))])
}
order(21, 1, 'shipped', 1.6 * DAY)
order(21, 5, 'signed', 9 * DAY)
order(21, 4, 'signed', 70 * DAY)
order(22, 6, 'signed', 5 * DAY)
order(22, 8, 'paid', 0.3 * DAY)
for (const c of customers.slice(2)) {
  for (let i = 0; i < 1 + Math.floor(rand() * 2); i++) order(c, pick(products).id, pick(['signed', 'signed', 'signed', 'shipped', 'refunded']), (4 + rand() * 60) * DAY)
}
insert('kf_order', 'id, order_no, user_id, product_id, amount, status, express_company, express_no, express_step, paid_at, shipped_at, signed_at', orders)

// ---------- 最近两周的咨询 ----------
const convs = []
const messages = []
const tickets = []
const logs = []
const usage = []
const answerable = cases.filter((c) => c.set === 'dev' && c.kind === 'answer')
/** 从正确的小节里取头两句当回答 */
function answerOf(c) {
  const d = docs.find((x) => x.id === c.docId)
  const part = d.content.split('## ').find((s) => s.trim().startsWith(c.section)) || d.content
  const body = part.trim().split('\n').slice(1).join(' ')
  const text = body.split(/(?<=[。；])/).slice(0, 2).join('').trim()
  return { text: text + '[1]', citations: [{ n: 1, docId: d.id, title: d.title, section: c.section, snippet: body.slice(0, 120) }], cached: false, degraded: false, stopped: false, demo: true }
}
const say = (conv, sender, senderId, content, when, questionId = null, feedback = 0) => {
  messages.push([messages.length + 1, conv, sender, senderId, 'text', JSON.stringify(typeof content === 'string' ? { text: content } : content), questionId, feedback, raw(ago(when))])
  return messages.length
}
const TRANSFER = [
  ['插头这里有点焦味，还能用吗', '安全', 'high', '起火冒烟', '让顾客停用并寄回检测，换了一台新的', 0.14],
  ['我要投诉，说好的赠品没给', '投诉', 'high', '投诉和维权', '核实是漏发，已经补发赠品并道歉', 0.12],
  ['退款三天了还没到账', '退款', 'high', '钱不对', '查到退款已经原路退回，银行处理要多两天，告诉顾客查看方式', 0.12],
  ['能不能寄到国外', '咨询', 'low', '知识库里没找到', '目前只发国内，建议寄给国内亲友转寄', 0.2],
  ['有没有黑色的', '咨询', 'low', '知识库里没找到', '目前只有白色，黑色还没有上架计划', 0.2],
  ['说了半天没说到点子上', '咨询', 'low', '顾客自己要转', '重新讲了一遍安装步骤，解决了', 0.22],
]
const TODAY = 0.4 * DAY
for (let day = 13; day >= 0; day--) {
  const count = 6 + Math.floor(rand() * 6) + (13 - day) / 3
  for (let i = 0; i < count; i++) {
    const convId = convs.length + 1
    const who = pick(customers.slice(2))
    let at = day * DAY + TODAY * rand() + 1800
    const start = at
    const first = pick(answerable)
    const turns = 1 + Math.floor(rand() * 2)
    for (let t = 0; t < turns; t++) {
      const c = t === 0 ? first : pick(answerable)
      const asked = say(convId, 'customer', who, c.question, at)
      say(convId, 'ai', null, answerOf(c), at - 6, asked, rand() < 0.3 ? 1 : rand() < 0.08 ? -1 : 0)
      const prompt = 620 + Math.floor(rand() * 600)
      const done = 50 + Math.floor(rand() * 90)
      const tier = rand() < 0.18 ? 'cache' : rand() < 0.08 ? 'cheap' : 'main'
      const cost = tier === 'main' ? prompt * 4 + done * 12 : tier === 'cheap' ? prompt * 0.5 + done * 1.5 : 0
      usage.push([who, convId, 'answer', tier === 'cache' ? '现成答案' : tier === 'main' ? '演示-主力' : '演示-便宜', tier, tier === 'cache' ? 0 : prompt, tier === 'cache' ? 0 : done,
        tier === 'cache' ? prompt + done : 0, Math.round(cost), 1, raw(ago(at - 5))])
      at -= 60 + rand() * 120
    }
    // 越往后转人工的越少：知识库在一点点变全
    let ticketId = null
    let agent = null
    if (rand() < 0.2 + day * 0.017) {
      const [text, category, risk, reason, resolution] = pick(TRANSFER)
      say(convId, 'customer', who, text, at)
      say(convId, 'system', null, '这个问题转给人工客服了。前面聊的他都看得到，不用再说一遍。', at - 1)
      agent = pick([11, 12])
      ticketId = tickets.length + 1
      const took = 60 + rand() * 500
      const spent = 300 + rand() * 1200
      say(convId, 'agent', agent, '您好，前面的我看过了。' + resolution + '。', at - took - 60)
      tickets.push([ticketId, convId, who, agent, text, category, risk, reason, null, 'done', resolution, raw(ago(at - 7200)), raw(ago(at)), raw(ago(at - took)), raw(ago(at - took - spent))])
      const name = users.find((u) => u[0] === agent)[3]
      logs.push([ticketId, '系统', '工单已建好，等客服来接', raw(ago(at))], [ticketId, name, '接了这张工单', raw(ago(at - took))], [ticketId, name, '已解决', raw(ago(at - took - spent))])
      at -= took + spent
    }
    convs.push([convId, who, 'closed', agent, ticketId, first.question.slice(0, 60), '', rand() < 0.5 ? 3 + Math.floor(rand() * 3) : null, raw(ago(start)), raw(ago(at)), raw(ago(at))])
  }
}

// 三张正等着人接的，一打开工作台就有活干
function waiting(who, question, category, risk, reason, hint, minutesAgo, dueMinutes, chat) {
  const convId = convs.length + 1
  const ticketId = tickets.length + 1
  let at = minutesAgo * 60 + chat.length * 40
  const tried = []
  for (const c of chat) {
    const asked = say(convId, 'customer', who, c.question, at)
    const answer = answerOf(c)
    say(convId, 'ai', null, answer, at - 5, asked, -1)
    tried.push({ q: c.question, a: answer.text, feedback: -1 })
    at -= 40
  }
  say(convId, 'customer', who, question, minutesAgo * 60)
  say(convId, 'system', null, '这个问题转给人工客服了。前面聊的他都看得到，不用再说一遍。', minutesAgo * 60 - 1)
  const summary = chat.length ? `顾客一共问了 ${chat.length + 1} 句，先问的是“${chat[0].question}”，最后卡在“${question}”。` : `顾客一共问了 1 句，先问的是“${question}”。`
  tickets.push([ticketId, convId, who, null, question, category, risk, reason, JSON.stringify({ question, summary, hint, tried, orders: [] }), 'open', '',
    raw(`NOW(3) + INTERVAL ${dueMinutes - minutesAgo} MINUTE`), raw(ago(minutesAgo * 60)), null, null])
  logs.push([ticketId, '系统', '工单已建好，等客服来接', raw(ago(minutesAgo * 60))])
  convs.push([convId, who, 'waiting', null, ticketId, (chat[0]?.question || question).slice(0, 60), question.slice(0, 60), null, raw(ago(minutesAgo * 60 + 200)), raw(ago(minutesAgo * 60)), null])
}
waiting(24, '电磁炉用着用着冒了一下火花，吓死我了', '安全', 'high', '起火冒烟', '先确认人有没有事、电断了没有，再问经过。让他拍照留着东西，别再通电。', 4, 30, [])
waiting(27, '你们这个能不能刻字，想送人', '咨询', 'low', '知识库里没找到', 'AI 没答上来的问题，答完记得勾“教给 AI”。', 26, 1440, [answerable[3]])
waiting(31, '讲的都不对，换个人来', '咨询', 'low', '顾客自己要转', 'AI 没答上来的问题，答完记得勾“教给 AI”。', 48, 1440, [answerable[7], answerable[12]])

insert('kf_conversation', 'id, customer_id, status, agent_id, ticket_id, title, last_text, rating, created_at, last_at, closed_at', convs)
insert('kf_message', 'id, conv_id, sender, sender_id, type, content, question_id, feedback, created_at', messages)
insert('kf_ticket', 'id, conv_id, customer_id, agent_id, title, category, risk, reason, handoff, status, resolution, due_at, created_at, taken_at, done_at', tickets)
insert('kf_ticket_log', 'ticket_id, actor, text, created_at', logs)
insert('kf_usage', 'user_id, conv_id, purpose, model, tier, prompt_tokens, completion_tokens, saved_tokens, cost, estimated, created_at', usage)

// 上面这些咨询引用过哪些文章、碰到过哪些规则，次数要对得上
const tally = (list) => list.reduce((m, x) => m.set(x, (m.get(x) || 0) + 1), new Map())
const cited = messages.filter((m) => m[2] === 'ai').flatMap((m) => JSON.parse(m[5]).citations.map((c) => c.docId))
for (const [id, n] of tally(cited)) out.push(`UPDATE kf_doc SET hits = ${n}, updated_at = updated_at WHERE id = ${id};`)
for (const [name, n] of tally(tickets.map((t) => t[7]))) {
  if (rules.some((r) => r.name === name)) out.push(`UPDATE kf_risk_rule SET hits = ${n} WHERE name = ${cell(name)};`)
}

fs.writeFileSync(path.join(here, '02-data.sql'), out.join('\n') + '\n')
console.log(`写好了：${users.length} 个账号，${docs.length} 篇文章，${cases.length + extra.length + extraRisk.length} 道题，${orders.length} 个订单，${convs.length} 次咨询，${tickets.length} 张工单`)
