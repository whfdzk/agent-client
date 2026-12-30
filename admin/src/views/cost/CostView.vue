<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { adminApi } from '@/api/admin'
import type { Setting, UserCostLevel } from '@/api/types'
import BaseChart from '@/charts/BaseChart.vue'
import { cssColor, dayChart } from '@/charts/theme'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import FigureStrip, { type Figure } from '@/components/FigureStrip.vue'
import PageFrame from '@/components/PageFrame.vue'
import PickOne from '@/components/PickOne.vue'
import SettingsPanel from '@/components/SettingsPanel.vue'
import ToneTag from '@/components/ToneTag.vue'
import { useRequest } from '@/composables/useRequest'
import { formatMoney, formatNumber, formatRate, moneyDigits } from '@/utils/format'
import { COST_LEVEL_LABEL, purposeLabel, tierLabel } from '@/utils/labels'

const DAYS = [
  { value: 7, label: '最近 7 天' },
  { value: 14, label: '14 天' },
  { value: 30, label: '30 天' },
]
const days = ref(14)
const { data, error, loading, run } = useRequest(() => adminApi.cost(days.value))
watch(days, () => run(), { immediate: true })

const figures = computed<Figure[]>(() => {
  if (!data.value) return []
  const t = data.value.total
  // 花的和省的放在一起看，小数位数要一样
  const digits = moneyDigits(t.cost, t.savedCost)
  return [
    { label: '花了', value: formatMoney(t.cost, digits), note: `${formatNumber(t.tokens)} token`, main: true },
    {
      label: '用现成答案省下',
      value: formatMoney(t.savedCost, digits),
      note: `约 ${formatNumber(t.savedTokens)} token，按主力模型估`,
      main: true,
    },
    { label: '一共答了', value: `${formatNumber(t.calls)} 次` },
    { label: '用了现成答案的', value: t.calls ? formatRate(t.cacheRate) : '—', note: '同样的问题答过，一分钱没花' },
    { label: '换了便宜模型的', value: t.calls ? formatRate(t.cheapRate) : '—', note: '有人今天用得太多，自动降级' },
  ]
})

/** 三种答法，颜色从深到浅正好是从贵到便宜 */
const KINDS = [
  { key: 'main', name: '主力模型', color: '--brand' },
  { key: 'cheap', name: '便宜模型', color: '--chart-mid' },
  { key: 'cached', name: '现成答案', color: '--chart-light' },
] as const

const callChart = computed(() =>
  dayChart({
    days: data.value!.days.map((d) => d.day),
    format: (v) => `${formatNumber(v)} 次`,
    series: KINDS.map(({ key, name, color }) => ({
      name,
      type: 'bar',
      stack: 'calls',
      color: cssColor(color),
      data: data.value!.days.map((d) => d[key]),
    })),
  }),
)

const costChart = computed(() => {
  const costs = data.value!.days.map((d) => d.cost)
  const digits = moneyDigits(...costs)
  return dayChart({
    days: data.value!.days.map((d) => d.day),
    format: (v) => formatMoney(v, digits),
    series: [{ name: '花了', type: 'bar', color: cssColor('--brand'), data: costs }],
  })
})

const purposeDigits = computed(() => moneyDigits(...(data.value?.purposes ?? []).map((p) => p.cost)))
const userDigits = computed(() => moneyDigits(...(data.value?.users ?? []).map((u) => u.cost)))

const isLimit = (s: Setting) => s.name.startsWith('cost.')
const isPrice = (s: Setting) => s.name.startsWith('price.')
const LEVEL_TONE = { normal: 'plain', cheap: 'mid', blocked: 'high' } as const
</script>

<template>
  <PageFrame desc="AI 每说一句话都要花钱，都记在这里">
    <template #tools><PickOne v-model="days" label="看几天" :options="DAYS" /></template>

    <ErrorNotice v-if="error" :message="error" @retry="run()" />
    <div v-if="loading && !data" v-loading="true" class="first-load" />

    <div v-if="data" v-loading="loading">
      <FigureStrip :figures="figures" />

      <div class="grid">
        <section class="sheet">
          <h2>每天花多少</h2>
          <BaseChart :option="costChart" label="每天花多少钱" group="cost" />
        </section>
        <section class="sheet">
          <h2>
            每天怎么答的
            <span v-for="kind in KINDS" :key="kind.key" class="legend">
              <i :style="{ background: `var(${kind.color})` }" />{{ kind.name }}
            </span>
          </h2>
          <BaseChart :option="callChart" label="每天用主力模型、便宜模型、现成答案各多少次" group="cost" />
        </section>

        <section class="sheet">
          <h2>钱花在什么事上</h2>
          <el-table :data="data.purposes">
            <el-table-column label="用途" min-width="110">
              <template #default="{ row }">{{ purposeLabel(row.purpose) }}</template>
            </el-table-column>
            <el-table-column label="次数" align="right" min-width="80">
              <template #default="{ row }">{{ formatNumber(row.calls) }}</template>
            </el-table-column>
            <el-table-column label="token" align="right" min-width="100">
              <template #default="{ row }">{{ formatNumber(row.tokens) }}</template>
            </el-table-column>
            <el-table-column label="花了" align="right" min-width="110">
              <template #default="{ row }">{{ formatMoney(row.cost, purposeDigits) }}</template>
            </el-table-column>
            <template #empty><EmptyHint title="这几天没有调过模型" /></template>
          </el-table>
        </section>

        <section class="sheet">
          <h2>谁用得多 <span class="muted small">最多列 20 个</span></h2>
          <el-table :data="data.users" max-height="330">
            <el-table-column label="谁" prop="nickname" min-width="110" show-overflow-tooltip />
            <el-table-column label="次数" align="right" min-width="70">
              <template #default="{ row }">{{ formatNumber(row.calls) }}</template>
            </el-table-column>
            <el-table-column label="token" align="right" min-width="90">
              <template #default="{ row }">{{ formatNumber(row.tokens) }}</template>
            </el-table-column>
            <el-table-column label="花了" align="right" min-width="100">
              <template #default="{ row }">{{ formatMoney(row.cost, userDigits) }}</template>
            </el-table-column>
            <el-table-column label="今天" min-width="122">
              <template #default="{ row }">
                <ToneTag :tone="LEVEL_TONE[row.level as UserCostLevel]">{{ COST_LEVEL_LABEL[row.level as UserCostLevel] }}</ToneTag>
              </template>
            </el-table-column>
            <template #empty><EmptyHint title="这几天没有人用过" /></template>
          </el-table>
        </section>

        <section class="sheet">
          <h2>单价 <span class="muted small">每一百万个 token 多少元</span></h2>
          <p class="example">这是示例单价，不是哪家模型的真实报价。用了真模型以后，照那家的价目表改，上面算的钱才准。</p>
          <el-table :data="data.prices">
            <el-table-column label="哪种" min-width="90">
              <template #default="{ row }">{{ tierLabel(row.tier) }}</template>
            </el-table-column>
            <el-table-column label="现在用的模型" prop="model" min-width="130" show-overflow-tooltip />
            <el-table-column label="给它看的" align="right" min-width="90">
              <template #default="{ row }">¥{{ row.input }}</template>
            </el-table-column>
            <el-table-column label="它写出来的" align="right" min-width="90">
              <template #default="{ row }">¥{{ row.output }}</template>
            </el-table-column>
          </el-table>
          <SettingsPanel class="prices" :show="isPrice" />
        </section>

        <section class="sheet">
          <h2>用多少算多 <span class="muted small">改完马上生效</span></h2>
          <SettingsPanel :show="isLimit" />
        </section>
      </div>
    </div>
  </PageFrame>
</template>

<style scoped lang="scss">
.first-load {
  height: 360px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  align-items: start;
  margin-top: 16px;
}

h2 {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  align-items: baseline;
  margin-bottom: 10px;

  span {
    font-weight: 400;
  }
}

.legend {
  display: inline-flex;
  gap: 5px;
  align-items: center;
  color: var(--ink-2);
  font-size: 13px;

  i {
    width: 10px;
    height: 10px;
    border-radius: 2px;
  }
}

.example {
  margin-bottom: 10px;
  padding: 7px 12px;
  color: var(--mid);
  font-size: 13px;
  background: var(--mid-wash);
  border-radius: 3px;
}

.prices {
  margin-top: 10px;
}
</style>
