// 跑后端的自动测试。数据库和 Redis 用 .env 里配的那一套
// 会往数据库里造几条编号 990000 以上的数据，跑完自己删掉，平时的工单、订单、知识库内容不动，个别文章的“被引用次数”会多几次
// 用法：先停掉项目，再 node scripts/test.mjs DeskFlowTest，只跑这一个；不写名字就全跑
import fs from 'node:fs'
import { RUN_FILE, loadEnv, runIn } from './common.mjs'

if (fs.existsSync(RUN_FILE)) {
  console.log('项目还开着，会和测试抢同一个 Redis。先停掉，再跑测试。')
  process.exit(1)
}
loadEnv()
process.env.AI_API_KEY = '' // 测试一律用演示模式，不调真模型
const name = process.argv[2]
runIn('server', name ? `mvn -q test -Dtest=${name}` : 'mvn -q test', name ? `正在跑 ${name}……` : '正在跑全部测试，要一两分钟……')
console.log('都通过了')
