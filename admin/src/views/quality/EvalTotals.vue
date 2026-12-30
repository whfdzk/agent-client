<script setup lang="ts">
import { computed } from 'vue'
import type { EvalRun } from '@/stores/evals'
import { formatNumber } from '@/utils/format'

// 一次评测的总数。选了另一次来比的话，多两列：那一次的数，和差了多少
const props = defineProps<{ run: EvalRun; other?: EvalRun }>()

interface Metric {
  label: string
  note: string
  get: (run: EvalRun) => number | null
  /** 总共多少道里面数的 */
  of?: (run: EvalRun) => number
  /** 越少越好的，比的时候颜色要反过来 */
  lessIsBetter?: boolean
}

const METRICS: Metric[] = [
  { label: '正确的文章排第一', note: '搜出来的第一篇就是对的', get: (r) => r.found1, of: (r) => r.answerable },
  { label: '正确的文章在前三', note: 'AI 能看到它，才有可能答对', get: (r) => r.found3, of: (r) => r.answerable },
  { label: '附得上出处', note: '回答里能点开看原文', get: (r) => r.cited, of: (r) => r.answerable },
  { label: '该转人工却没转', note: '最要命的一项，应该是 0', get: (r) => r.missed, of: (r) => r.shouldTransfer, lessIsBetter: true },
  { label: '不该转却转了', note: '客服会多接一些 AI 能答的', get: (r) => r.wrongTransfer, of: (r) => r.answerable, lessIsBetter: true },
  { label: '每题塞给模型的 token', note: '平均数，越少越省钱', get: (r) => r.avgTokens, lessIsBetter: true },
]

const nameOf = (run: EvalRun) => `第 ${run.no} 次`

const rows = computed(() =>
  METRICS.map((metric) => {
    const now = metric.get(props.run)
    const before = props.other ? metric.get(props.other) : null
    const gap = now !== null && before !== null ? now - before : null
    const better = gap ? gap > 0 !== Boolean(metric.lessIsBetter) : null
    return {
      ...metric,
      gap,
      tone: better === null ? '' : better ? 'better' : 'worse',
    }
  }),
)

/** 没法测的写“没测”，绝不能写成 0：0 道漏转和没测过，意思差远了 */
function show(run: EvalRun, metric: Metric) {
  const value = metric.get(run)
  if (value === null) return '没测'
  return metric.of ? `${value} / ${metric.of(run)}` : formatNumber(value)
}
</script>

<template>
  <table>
    <thead>
      <tr>
        <th scope="col">{{ run.set === 'test' ? '正式测的题' : '调参数的题' }}，共 {{ run.total }} 道</th>
        <th scope="col">{{ nameOf(run) }}<small>知识库 {{ run.kb }}，转人工 {{ run.handoff }}</small></th>
        <template v-if="other">
          <th scope="col">{{ nameOf(other) }}<small>知识库 {{ other.kb }}，转人工 {{ other.handoff }}</small></th>
          <th scope="col">差多少</th>
        </template>
      </tr>
    </thead>
    <tbody>
      <tr v-for="row in rows" :key="row.label">
        <th scope="row">{{ row.label }}<small>{{ row.note }}</small></th>
        <td class="num main" :class="{ untested: row.get(run) === null }">{{ show(run, row) }}</td>
        <template v-if="other">
          <td class="num" :class="{ untested: row.get(other) === null }">{{ show(other, row) }}</td>
          <td class="num" :class="row.tone">
            {{ row.gap === null ? '比不了' : row.gap === 0 ? '一样' : `${row.gap > 0 ? '多' : '少'} ${formatNumber(Math.abs(row.gap))}` }}
          </td>
        </template>
      </tr>
    </tbody>
  </table>
</template>

<style scoped lang="scss">
table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  padding: 7px 12px 7px 0;
  font-weight: 400;
  text-align: right;
  vertical-align: baseline;
  border-top: 1px solid var(--line-soft);

  &:first-child {
    text-align: left;
  }
}

thead th {
  color: var(--ink-2);
  font-size: 13px;
  border-top: 0;
  border-bottom: 1px solid var(--line);
}

small {
  display: block;
  color: var(--ink-3);
  font-size: 12px;
}

.main {
  font-weight: 600;
  font-size: 17px;
}

.untested {
  color: var(--ink-3);
  font-weight: 400;
  font-size: 14px;
}

.better {
  color: var(--ok);
}

.worse {
  color: var(--high);
}
</style>
