// 建库、建表、导入测试数据。会清掉这个库里原来的内容
// 用法：先在 bench 目录 npm install，再 node scripts/initdb.mjs
// 装了 mysql 命令行的话，也可以直接执行 sql 目录里的两个文件
import fs from 'node:fs'
import path from 'node:path'
import { createRequire } from 'node:module'
import { ROOT, loadEnv } from './common.mjs'

loadEnv()
const env = process.env
const name = env.DB_NAME || 'xunda'
if (!/^\w+$/.test(name)) throw new Error('库名只能用字母、数字、下划线')
const mysql = createRequire(path.join(ROOT, 'bench', 'package.json'))('mysql2/promise')
const conn = await mysql.createConnection({
  host: env.DB_HOST || '127.0.0.1',
  port: Number(env.DB_PORT || 3306),
  user: env.DB_USER || 'root',
  password: env.DB_PASSWORD || '',
  multipleStatements: true,
})
for (const file of ['01-schema.sql', '02-data.sql']) {
  // 库名写在 sql 文件最前面，.env 里换了名字就跟着换
  const sql = fs.readFileSync(path.join(ROOT, 'sql', file), 'utf8')
  await conn.query(sql.replace(/^((?:CREATE DATABASE IF NOT EXISTS|USE) )xunda\b/gm, `$1${name}`))
  console.log('导入完', file)
}
await conn.end()
