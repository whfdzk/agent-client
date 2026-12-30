<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import type { EvalSet } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import PageFrame from '@/components/PageFrame.vue'
import PickOne from '@/components/PickOne.vue'
import VersionPick from '@/components/VersionPick.vue'
import { useAction } from '@/composables/useAction'
import { useAppStore } from '@/stores/app'
import { useEvalStore, type EvalRun } from '@/stores/evals'
import { formatClock } from '@/utils/format'
import EvalRows from './EvalRows.vue'
import EvalTotals from './EvalTotals.vue'

const app = useAppStore()
const evals = useEvalStore()

const SETS: { value: EvalSet; label: string }[] = [
  { value: 'dev', label: '调参数的题' },
  { value: 'test', label: '正式测的题' },
]
const form = reactive({ set: 'dev' as EvalSet, kb: app.version('kb'), handoff: app.version('handoff') })

const currentNo = ref(evals.runs[0]?.no)
const otherNo = ref<number>()
const current = computed(() => evals.runs.find((run) => run.no === currentNo.value))
/** 题不一样，数放在一起没有意义，所以只能和同一份题的比 */
const comparable = computed(() => evals.runs.filter((run) => run.set === current.value?.set && run.no !== currentNo.value))
const other = computed(() => comparable.value.find((run) => run.no === otherNo.value))

const nameOf = (run: EvalRun) =>
  `第 ${run.no} 次 ${formatClock(run.at)}，${run.set === 'test' ? '正式题' : '调参题'}，知识库 ${run.kb}，转人工 ${run.handoff}`

const { busyKey, act } = useAction()

async function start() {
  const previous = currentNo.value
  await act(
    'run',
    async () => {
      currentNo.value = (await evals.run(form.set, form.kb, form.handoff)).no
      otherNo.value = previous // 自动和上一次比，换个版本再跑一遍就能看出差别
    },
    '跑完了',
  )
}
</script>

<template>
  <PageFrame desc="拿一批知道答案的题，看搜得准不准、该转的转没转。不调模型，不花钱">
    <form class="sheet run" @submit.prevent="start">
      <PickOne v-model="form.set" label="用哪份题" :options="SETS" />
      <VersionPick v-model="form.kb" label="知识库" :titles="['整篇塞', '切块按向量搜', '两路搜再排序']" />
      <VersionPick v-model="form.handoff" label="转人工" :titles="['让模型自己判断', '没查到资料就转', '按业务分风险']" />
      <el-button type="primary" native-type="submit" :loading="busyKey === 'run'">
        {{ busyKey === 'run' ? '正在跑' : '跑一遍' }}
      </el-button>
      <p class="muted small">改参数、改规则时只看“调参数的题”，改好了再用“正式测的题”测一次。照着正式题去改，分数再高也不算数。</p>
    </form>

    <template v-if="current">
      <section class="sheet totals">
        <div class="bar">
          <el-select v-model="currentNo" aria-label="看哪一次">
            <el-option v-for="run in evals.runs" :key="run.no" :label="nameOf(run)" :value="run.no" />
          </el-select>
          <span class="muted">和</span>
          <el-select v-model="otherNo" clearable placeholder="选一次来比" aria-label="和哪一次比" :disabled="!comparable.length">
            <el-option v-for="run in comparable" :key="run.no" :label="nameOf(run)" :value="run.no" />
          </el-select>
          <span class="muted">比</span>
          <span class="muted small num took">这次用了 {{ current.took }} 毫秒</span>
        </div>

        <p v-if="current.untested" class="untested">
          <b>第 {{ current.no }} 次有没测到的：</b>{{ current.untested }}
        </p>
        <p v-if="other?.untested" class="untested"><b>第 {{ other.no }} 次有没测到的：</b>{{ other.untested }}</p>

        <EvalTotals :run="current" :other="other" />
      </section>

      <section class="sheet"><EvalRows :key="`${current.no}-${other?.no}`" :run="current" :other="other" /></section>
    </template>
    <EmptyHint v-else title="还没有跑过" desc="选好题和版本，点“跑一遍”。多跑几次换不同的版本，就能放在一起比" />
  </PageFrame>
</template>

<style scoped lang="scss">
.run {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
  align-items: center;
  margin-bottom: 16px;

  p {
    flex-basis: 100%;
  }
}

.totals {
  margin-bottom: 16px;
}

.bar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 12px;

  .el-select {
    width: 350px;
  }
}

.took {
  margin-left: auto;
}

.untested {
  margin-bottom: 10px;
  padding: 8px 14px;
  color: var(--mid);
  font-size: 13px;
  background: var(--mid-wash);
  border: 1px solid var(--mid-line);
  border-radius: 4px;
}
</style>
