// 把后端、客服和管理端、顾客端都起来
// 用法：node scripts/start.mjs
import fs from 'node:fs'
import path from 'node:path'
import { spawn, spawnSync } from 'node:child_process'
import { ROOT, RUN_FILE, isRunning, loadEnv, runIn, windows } from './common.mjs'

loadEnv()
const env = process.env
const port = Number(env.SERVER_PORT || 8080)
const adminPort = env.ADMIN_PORT || '5173'
const appPort = env.APP_PORT || '5174'
const jar = path.join(ROOT, 'server', 'target', 'desk-server.jar')
const java = env.JAVA_HOME ? path.join(env.JAVA_HOME, 'bin', windows ? 'java.exe' : 'java') : 'java'

check()
if (needBuild(jar)) runIn('server', 'mvn -q -DskipTests package', '第一次运行，或者后端代码改过，先打包后端……')
for (const dir of ['admin', 'app']) {
  if (!fs.existsSync(path.join(ROOT, dir, 'node_modules'))) runIn(dir, 'npm install', `安装 ${dir} 的依赖……`)
}
fs.mkdirSync(path.dirname(RUN_FILE), { recursive: true })

const running = []
start('后端', 'server.log', java, ['-Xmx384m', '-Dfile.encoding=UTF-8', '-jar', jar], {
  SERVER_PORT: String(port),
})
const api = `http://localhost:${port}`
// 不经过 npm，直接用 node 跑 vite：停的时候一个进程号就能停干净
start('客服和管理端', 'admin.log', process.execPath, [path.join(ROOT, 'admin/node_modules/vite/bin/vite.js')], { VITE_PORT: adminPort, VITE_API: api }, 'admin')
start('顾客端', 'app.log', process.execPath, [path.join(ROOT, 'app/node_modules/@dcloudio/vite-plugin-uni/bin/uni.js')], { VITE_PORT: appPort, VITE_API: api }, 'app')
fs.writeFileSync(RUN_FILE, JSON.stringify(running, null, 2))

await waitFor(`${api}/api/client-config`, 'server.log')
await waitFor(`http://localhost:${adminPort}/`, 'admin.log')
await waitFor(`http://localhost:${appPort}/`, 'app.log')
console.log(`
都起来了：
  顾客端  http://localhost:${appPort}/        顾客 abei 或 xiaoyu，密码 123456
  客服端  http://localhost:${adminPort}/        客服 xiaohe 或 laojin，密码 123456
  管理端  http://localhost:${adminPort}/?u=admin 账号 admin，密码 admin123
  后端    ${port} 端口，日志在 logs 目录
停止用 ${windows ? 'stop.cmd' : 'node scripts/stop.mjs'}`)
process.exit(0)

function check() {
  if (isRunning()) {
    console.log('好像已经在运行了。先停掉再启动。')
    process.exit(1)
  }
  // java -version 的内容是写到错误输出里的
  const out = String(spawnSync(java, ['-version']).stderr || '')
  const version = Number(/version "(\d+)/.exec(out)?.[1] || 0)
  if (version < 17) {
    console.error(`要 JDK 17 以上，现在是 ${version || '没找到'}。装好后把 JAVA_HOME 指过去。`)
    process.exit(1)
  }
}

function start(name, logName, command, args, extra, dir = 'server') {
  const log = fs.openSync(path.join(ROOT, 'logs', logName), 'w')
  const child = spawn(command, args, {
    cwd: path.join(ROOT, dir), env: { ...env, ...extra }, detached: true, windowsHide: true, stdio: ['ignore', log, log],
  })
  child.unref()
  running.push({ name, pid: child.pid })
  console.log(`启动 ${name}，进程号 ${child.pid}`)
}

async function waitFor(url, logName) {
  const end = Date.now() + 120000
  while (Date.now() < end) {
    try {
      if ((await fetch(url)).ok) return
    } catch {
      // 还没好
    }
    await new Promise((r) => setTimeout(r, 700))
  }
  console.error(`${url} 两分钟还没起来，看看 logs/${logName}`)
  process.exit(1)
}

/** 要不要重新打包：没打过包，或者后端的代码、配置比包新 */
function needBuild(file) {
  if (!fs.existsSync(file)) return true
  const built = fs.statSync(file).mtimeMs
  const dirs = [path.join(ROOT, 'server', 'src', 'main')]
  const files = dirs.flatMap((dir) => [dir, ...fs.readdirSync(dir, { recursive: true }).map((name) => path.join(dir, name))])
  if (![path.join(ROOT, 'server', 'pom.xml'), ...files].some((one) => fs.statSync(one).mtimeMs > built)) return false
  // 先删掉旧包。代码改了又改回去，Maven 会觉得内容没变，不重写这个包，包的时间就一直是旧的，每次启动都要白打包一遍
  try {
    fs.rmSync(file, { maxRetries: 3 })
  } catch {
    console.error('\n后端代码改过，要重新打包，可是旧的包删不掉：多半是后端还开着。先运行 stop，再启动')
    process.exit(1)
  }
  return true
}
