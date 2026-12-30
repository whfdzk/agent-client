// 实测中途被关掉时，用它把剩下的测试数据清掉，后端要开着
import { clean, closeAll, reindex } from './lib.mjs'
await clean()
await reindex()
await closeAll()
console.log('测试数据清干净了')
