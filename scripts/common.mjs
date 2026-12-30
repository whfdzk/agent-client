// 启动、停止、导入数据三个脚本共用的
import fs from 'node:fs'
import path from 'node:path'
import { spawnSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

export const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
export const RUN_FILE = path.join(ROOT, 'logs', 'running.json')
export const windows = process.platform === 'win32'

/** 有 .env 就读进来，已经在环境变量里的不覆盖 */
export function loadEnv() {
  const file = path.join(ROOT, '.env')
  if (!fs.existsSync(file)) return
  for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const i = line.indexOf('=')
    if (i < 1 || line.trim().startsWith('#')) continue
    const key = line.slice(0, i).trim()
    if (process.env[key] === undefined) process.env[key] = line.slice(i + 1).trim()
  }
}

/** 在某个目录里跑一条命令，跑完才返回；失败就退出 */
export function runIn(dir, command, title) {
  console.log(title)
  const r = spawnSync(command, { cwd: path.join(ROOT, dir), shell: true, stdio: 'inherit' })
  if (r.status !== 0) {
    console.error(`没成功：${command}`)
    process.exit(1)
  }
}

/** 这个进程号现在还是不是我们启动的。电脑重启以后，旧的进程号可能已经分给了别的程序，不能照着就关 */
export function isOurs(pid) {
  isOurs.pids ??= ourPids() // 问一次系统就够，后面几个进程接着用
  return isOurs.pids.includes(Number(pid))
}

/** 问系统：现在在跑的程序里，哪些的启动命令带着这个项目的目录。Windows 问 PowerShell，Mac 和 Linux 问 pgrep */
function ourPids() {
  const dir = ROOT + path.sep
  const ask = 'Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -and $_.CommandLine.IndexOf($env:OUR_DIR, [StringComparison]::OrdinalIgnoreCase) -ge 0 } | ForEach-Object { $_.ProcessId }'
  const r = windows
    ? spawnSync('powershell', ['-NoProfile', '-Command', ask], { env: { ...process.env, OUR_DIR: dir }, encoding: 'utf8', windowsHide: true })
    : spawnSync('pgrep', ['-f', dir.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')], { encoding: 'utf8' })
  // pgrep 一个都没找到时返回 1，不算出错
  if (r.error || r.status > (windows ? 0 : 1)) {
    console.error('查不到电脑上正在跑的程序，怕关错，先什么都没动。可以自己在任务管理器里结束这个项目的 java 和 node')
    process.exit(1)
  }
  return r.stdout.split(/\s+/).filter(Boolean).map(Number)
}

/** 上次启动的几个程序还有没有在跑。只有记录、程序早就没了（比如没停就关了电脑），不算 */
export function isRunning() {
  if (!fs.existsSync(RUN_FILE)) return false
  return JSON.parse(fs.readFileSync(RUN_FILE, 'utf8')).some((one) => isOurs(one.pid))
}
