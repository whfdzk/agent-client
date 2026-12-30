// 停掉 start.mjs 起来的那几个进程，按记下的进程号停；停之前先核对，不碰别的程序
import fs from 'node:fs'
import { spawnSync } from 'node:child_process'
import { RUN_FILE, isOurs, windows } from './common.mjs'

if (!fs.existsSync(RUN_FILE)) {
  console.log('没有在运行')
  process.exit(0)
}
for (const { name, pid } of JSON.parse(fs.readFileSync(RUN_FILE, 'utf8'))) {
  try { if (!isOurs(pid)) throw new Error('现在不是我们的程序，跳到 catch，不动它')
    if (windows) spawnSync('taskkill', ['/PID', String(pid), '/T', '/F'])
    else process.kill(pid, 'SIGTERM')
    console.log(`停掉 ${name}（${pid}）`)
  } catch {
    console.log(`${name} 早就停了，没动别的程序`)
  }
}
fs.rmSync(RUN_FILE)
