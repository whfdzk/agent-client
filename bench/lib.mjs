// 实测脚本共用的东西：连数据库、造测试账号、切版本、算分位数、存结果
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import mysql from 'mysql2/promise'
import { loadEnv } from '../scripts/common.mjs'
import Redis from 'ioredis'
import WebSocket from 'ws'

loadEnv() // 和项目用同一份 .env
const env = process.env
export const API = env.API_BASE || `http://127.0.0.1:${env.SERVER_PORT || 8080}`

/** 测试用的账号和会话编号都从这里开始，和正常数据分开，测完好删 */
export const BASE = 900000

export const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
export const now = () => performance.now()

let pool, redis
export function db() {
  return (pool ||= mysql.createPool({
    host: env.DB_HOST || '127.0.0.1',
    port: +(env.DB_PORT || 3306),
    user: env.DB_USER || 'root',
    password: env.DB_PASSWORD || '',
    database: env.DB_NAME || 'xunda',
    connectionLimit: 4,
  }))
}
export function rds() {
  return (redis ||= new Redis({
    host: env.REDIS_HOST || '127.0.0.1',
    port: +(env.REDIS_PORT || 6379),
    password: env.REDIS_PASSWORD || undefined,
    db: +(env.REDIS_DB || 0),
  }))
}
export async function closeAll() {
  if (pool) await pool.end()
  if (redis) redis.disconnect()
}

export async function one(sql, args = []) {
  const [rows] = await db().query(sql, args)
  return rows[0]
}

export async function insertMany(table, columns, rows, size = 1000) {
  for (let i = 0; i < rows.length; i += size) {
    await db().query(`INSERT INTO ${table} (${columns}) VALUES ?`, [rows.slice(i, i + size)])
  }
}

// ---------- 接口 ----------

export function makeApi(token, base = API) {
  const call = async (method, url, body) => {
    const res = await fetch(base + url, {
      method,
      headers: { Authorization: 'Bearer ' + token, ...(body ? { 'Content-Type': 'application/json' } : {}) },
      body: body ? JSON.stringify(body) : undefined,
    })
    if (res.status === 401) throw Object.assign(new Error('没登录'), { unauthorized: true })
    const json = await res.json()
    if (json.code !== 0) throw Object.assign(new Error(json.msg), { code: json.code })
    return json.data
  }
  return {
    get: (u) => call('GET', u),
    post: (u, b) => call('POST', u, b || {}),
    put: (u, b) => call('PUT', u, b),
    del: (u) => call('DELETE', u),
  }
}

/** 直接往 Redis 里写登录凭证。正常登录每次要算一遍 BCrypt，几百个账号要算很久 */
export async function tokenFor(userId, role = 'user') {
  const token = 'bench-' + userId
  await rds().set('kf:token:' + token, JSON.stringify({ userId, nickname: '测试' + (userId % 100000), role }), 'EX', 3600)
  return token
}

export async function admin(base = API) {
  return makeApi(await tokenFor(1, 'admin'), base)
}

export async function setVersions(changes) {
  const a = await admin()
  for (const [key, version] of Object.entries(changes)) await a.put('/api/admin/versions', { key, version })
}

export const LATEST = { handoff: 3, kb: 3, learn: 3, cost: 3 }

// ---------- 造数据 ----------

/** 造一批顾客。编号都在 BASE 以上，和正常数据分开，测完好删 */
export async function makeCustomers(count, from = BASE + 1) {
  const ids = Array.from({ length: count }, (_, i) => from + i)
  await insertMany('kf_user', 'id, username, password_hash, nickname, role', ids.map((id) => [id, 'bench_' + id, '!', '测试' + (id % 100000), 'customer']))
  return ids
}

/** 删掉测试数据：测试顾客的咨询、工单、用量，还有从这些工单学来的文章。被作废的旧文章恢复原样 */
export async function clean() {
  const [t] = await db().query('SELECT id FROM kf_ticket WHERE customer_id >= ?', [BASE])
  if (t.length) {
    const ids = t.map((x) => x.id)
    const [learned] = await db().query('SELECT id FROM kf_doc WHERE ticket_id IN (?)', [ids])
    if (learned.length) {
      const docs = learned.map((x) => x.id)
      await db().query("UPDATE kf_doc SET status = 'published', replaced_by = NULL WHERE replaced_by IN (?)", [docs])
      await db().query('DELETE FROM kf_chunk WHERE doc_id IN (?)', [docs])
      await db().query('DELETE FROM kf_doc WHERE id IN (?)', [docs])
    }
    await db().query('DELETE FROM kf_ticket_log WHERE ticket_id IN (?)', [ids])
    await db().query('DELETE FROM kf_ticket WHERE id IN (?)', [ids])
  }
  await db().query('DELETE m FROM kf_message m JOIN kf_conversation c ON c.id = m.conv_id WHERE c.customer_id >= ?', [BASE])
  await db().query('DELETE u FROM kf_usage u JOIN kf_conversation c ON c.id = u.conv_id WHERE c.customer_id >= ?', [BASE])
  await db().query('DELETE FROM kf_conversation WHERE customer_id >= ?', [BASE])
  await db().query('DELETE FROM kf_user WHERE id >= ?', [BASE])
  await db().query('ALTER TABLE kf_user AUTO_INCREMENT = 1')
  for (const pattern of ['kf:token:bench-*', 'kf:tokens:*', 'kf:count:*', 'kf:rate:*', 'kf:answer:*']) {
    const keys = await rds().keys(pattern)
    if (keys.length) await rds().del(...keys)
  }
}

/** 直接改过数据库里的文章以后，让后端重新切块、重建索引 */
export async function reindex() {
  return (await admin()).post('/api/admin/kb/reindex')
}

/** 同时最多 limit 个一起跑 */
export async function each(items, limit, fn) {
  let i = 0
  await Promise.all(
    Array.from({ length: Math.min(limit, items.length) }, async () => {
      while (i < items.length) {
        const n = i++
        await fn(items[n], n)
      }
    }),
  )
}

// ---------- 统计和输出 ----------

export function pct(list, p) {
  const a = [...list].sort((x, y) => x - y)
  return a.length ? a[Math.min(a.length - 1, Math.floor(a.length * p))] : NaN
}
export const round = (n, d = 1) => Math.round(n * 10 ** d) / 10 ** d

export async function timeIt(fn, times) {
  const list = []
  for (let i = 0; i < times; i++) {
    const t = now()
    await fn(i)
    list.push(now() - t)
  }
  return { p50: round(pct(list, 0.5)), p99: round(pct(list, 0.99)) }
}

function cpuTimes() {
  let idle = 0
  let total = 0
  for (const c of os.cpus()) {
    idle += c.times.idle
    total += Object.values(c.times).reduce((a, b) => a + b, 0)
  }
  return { idle, total }
}

/** 开测前看一眼电脑忙不忙，忙的时候数字会偏大，要写进记录 */
export async function machine() {
  const a = cpuTimes()
  await sleep(1500)
  const b = cpuTimes()
  const busy = Math.round(100 * (1 - (b.idle - a.idle) / (b.total - a.total)))
  return {
    date: new Date().toLocaleString('zh-CN', { hour12: false }),
    cpu: os.cpus()[0].model.trim(),
    cores: os.cpus().length,
    memoryGb: round(os.totalmem() / 2 ** 30),
    freeGb: round(os.freemem() / 2 ** 30),
    cpuBusyBefore: busy + '%',
  }
}

export function table(head, rows) {
  return [`| ${head.join(' | ')} |`, `|${head.map(() => '---').join('|')}|`, ...rows.map((r) => `| ${r.join(' | ')} |`)].join('\n')
}

export function save(name, info, text) {
  const dir = path.join(path.dirname(fileURLToPath(import.meta.url)), 'results')
  fs.mkdirSync(dir, { recursive: true })
  const head = `时间 ${info.date}，${info.cpu}（${info.cores} 线程），内存 ${info.memoryGb} GB，开测前 CPU 占用 ${info.cpuBusyBefore}、空闲内存 ${info.freeGb} GB`
  fs.writeFileSync(path.join(dir, name + '.md'), head + '\n\n' + text + '\n')
  console.log('\n' + head + '\n\n' + text)
}

/** 每个脚本都这样跑：先清掉上次剩的，跑完切回第三版，再清干净 */
export async function run(main) {
  let code = 0
  try {
    await clean()
    await main(await machine())
  } catch (e) {
    console.error('没跑完：', e)
    code = 1
  } finally {
    try {
      await setVersions(LATEST)
      await clean()
      await reindex()
    } catch (e) {
      console.error('收尾出错：', e.message)
    }
    await closeAll()
    process.exit(code)
  }
}
