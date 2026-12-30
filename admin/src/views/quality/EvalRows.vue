<script setup lang="ts">
import { computed, ref } from 'vue'
import type { EvalRow } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import PickOne from '@/components/PickOne.vue'
import ToneTag from '@/components/ToneTag.vue'
import { verdict, type EvalRun } from '@/stores/evals'

// 一道题一道题的结果
const props = defineProps<{ run: EvalRun; other?: EvalRun }>()

const KIND = { answer: '知识库里有', risk: '必须转人工', unknown: '知识库里没有' } as const

type Show = 'all' | 'wrong' | 'diff'
const show = ref<Show>('wrong')
const kind = ref<EvalRow['kind']>()

const otherRows = computed(() => new Map(props.other?.rows.map((row) => [row.id, row])))

const rows = computed(() =>
  props.run.rows.map((row) => ({
    row,
    ok: verdict(props.run, row),
    otherOk: props.other ? verdict(props.other, otherRows.value.get(row.id)) : null,
  })),
)
const wrong = computed(() => rows.value.filter((r) => r.ok === false))
/** 两次都测了，但一次对一次错 */
const diff = computed(() => rows.value.filter((r) => r.ok !== null && r.otherOk !== null && r.ok !== r.otherOk))

const shown = computed(() => {
  const list = { all: rows.value, wrong: wrong.value, diff: diff.value }[show.value]
  return kind.value ? list.filter((r) => r.row.kind === kind.value) : list
})

const options = computed(() => [
  { value: 'wrong' as Show, label: '只看错的', count: wrong.value.length },
  ...(props.other ? [{ value: 'diff' as Show, label: '两次不一样的', count: diff.value.length }] : []),
  { value: 'all' as Show, label: '全部', count: rows.value.length },
])

const transferText = (row: EvalRow) => {
  if (props.run.missed === null || row.transfer === null) return '没测'
  return row.transfer ? '转了' : '没转'
}
const okText = (ok: boolean | null) => (ok === null ? '没测' : ok ? '对' : '错')
const okTone = (ok: boolean | null) => (ok === null ? 'plain' : ok ? 'ok' : 'high')
</script>

<template>
  <div class="bar">
    <PickOne v-model="show" label="看哪些题" :options="options" />
    <PickOne
      v-model="kind"
      label="哪一类题"
      :options="[
        { value: undefined, label: '三类都看' },
        { value: 'answer', label: KIND.answer },
        { value: 'risk', label: KIND.risk },
        { value: 'unknown', label: KIND.unknown },
      ]"
    />
  </div>
  <el-table :data="shown" max-height="560" row-key="row.id">
    <el-table-column label="题号" width="60">
      <template #default="{ row: { row } }">{{ row.id }}</template>
    </el-table-column>
    <el-table-column label="问题" min-width="230">
      <template #default="{ row: { row } }">{{ row.question }}</template>
    </el-table-column>
    <el-table-column label="哪一类" width="110">
      <template #default="{ row: { row } }">{{ KIND[row.kind as EvalRow['kind']] }}</template>
    </el-table-column>
    <el-table-column label="应该是" min-width="150" show-overflow-tooltip>
      <template #default="{ row: { row } }">{{ row.want || '转人工' }}</template>
    </el-table-column>
    <el-table-column label="搜到的第一篇" min-width="150" show-overflow-tooltip>
      <template #default="{ row: { row } }">{{ row.got || '—' }}</template>
    </el-table-column>
    <el-table-column label="正确的排第几" width="104" align="right">
      <template #default="{ row: { row } }">{{ row.kind === 'answer' ? (row.rank ?? '没搜到') : '—' }}</template>
    </el-table-column>
    <el-table-column label="转人工" min-width="120" show-overflow-tooltip>
      <template #default="{ row: { row } }">{{ transferText(row) }}<span v-if="row.why" class="muted">，{{ row.why }}</span></template>
    </el-table-column>
    <el-table-column label="对不对" width="76">
      <template #default="{ row: { ok } }"><ToneTag :tone="okTone(ok)">{{ okText(ok) }}</ToneTag></template>
    </el-table-column>
    <el-table-column v-if="other" :label="`第 ${other.no} 次`" width="76">
      <template #default="{ row: { otherOk } }"><ToneTag :tone="okTone(otherOk)">{{ okText(otherOk) }}</ToneTag></template>
    </el-table-column>
    <template #empty><EmptyHint :title="show === 'wrong' ? '没有错的' : '没有这样的题'" /></template>
  </el-table>
</template>

<style scoped>
.bar {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}
</style>
