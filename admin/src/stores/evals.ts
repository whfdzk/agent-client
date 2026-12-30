import { defineStore } from 'pinia'
import { shallowRef } from 'vue'
import { adminApi } from '@/api/admin'
import type { EvalResult, EvalRow, EvalSet } from '@/api/types'

export interface EvalRun extends EvalResult {
  /** 第几次跑，只用来在页面上区分 */
  no: number
  at: number
}

/** 跑过的评测留在内存里，翻去别的页面再回来还能接着比。刷新页面就没了，后端不存 */
export const useEvalStore = defineStore('evals', () => {
  const runs = shallowRef<EvalRun[]>([])
  let count = 0

  async function run(set: EvalSet, kb: number, handoff: number) {
    const result: EvalRun = { ...(await adminApi.runEval(set, kb, handoff)), no: ++count, at: Date.now() }
    // 一次一百多道题，留 10 次足够比了
    runs.value = [result, ...runs.value].slice(0, 10)
    return result
  }

  return { runs, run }
})

/** 这道题算对算错。转人工没法测的时候（missed 是 null），“该转”的那些题谈不上对错，返回 null */
export function verdict(run: EvalResult, row: EvalRow | undefined) {
  if (!row || (run.missed === null && row.kind !== 'answer')) return null
  return row.ok
}
