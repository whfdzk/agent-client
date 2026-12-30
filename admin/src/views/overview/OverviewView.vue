<script setup lang="ts">
import { computed } from 'vue'
import { adminApi } from '@/api/admin'
import { agentApi } from '@/api/agent'
import BaseChart from '@/charts/BaseChart.vue'
import { cssColor, dayChart } from '@/charts/theme'
import CountBars from '@/components/CountBars.vue'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import FigureStrip, { type Figure } from '@/components/FigureStrip.vue'
import PageFrame from '@/components/PageFrame.vue'
import RiskTag from '@/components/RiskTag.vue'
import { usePolling } from '@/composables/usePolling'
import { useRequest } from '@/composables/useRequest'
import { useAppStore } from '@/stores/app'
import { formatDuration, formatMoney, formatNumber, formatRate, formatTime, moneyDigits } from '@/utils/format'

const app = useAppStore()
const { data, error, loading, run } = useRequest(adminApi.overview)

/** 超时的工单没有单独的接口，把没结的都取来，自己挑出超时的，拖得最久的在前 */
const { data: late, run: loadLate } = useRequest(async () => {
  const pages = await Promise.all(
    (['open', 'doing'] as const).map((status) => agentApi.tickets({ page: 1, size: 100, status })),
  )
  return pages
    .flatMap((page) => page.list)
    .filter((ticket) => ticket.overdue)
    .sort((a, b) => a.dueAt - b.dueAt)
})

usePolling(async () => {
  await Promise.all([run({ silent: Boolean(data.value) }), loadLate({ silent: true })])
}, 30_000)

const figures = computed<Figure[]>(() => {
  if (!data.value) return []
  const { today, waiting, overdue } = data.value
  return [
    {
      label: 'AI 自己答完的',
      value: today.convs ? formatRate(today.autoRate) : '—',
      note: today.convs ? `${today.convs} 次咨询，${today.transferred} 次转了人工` : '今天还没有人来问',
      main: true,
    },
    { label: 'AI 回答', value: formatNumber(today.aiAnswers), note: `有用 ${today.up}，没用 ${today.down}` },
    { label: '新工单', value: formatNumber(today.tickets) },
    {
      label: '平均多久有人接',
      value: today.avgFirstReplySeconds ? formatDuration(today.avgFirstReplySeconds * 1000) : '—',
    },
    { label: '正在等人接', value: formatNumber(waiting), tone: waiting ? 'mid' : undefined },
    { label: '超时没处理完', value: formatNumber(overdue), tone: overdue ? 'high' : undefined },
    { label: '花了', value: formatMoney(today.cost), note: `${formatNumber(today.tokens)} token` },
  ]
})

const rateChart = computed(() =>
  dayChart({
    days: data.value!.days.map((d) => d.day),
    max: 1,
    format: (v) => formatRate(v),
    series: [
      {
        name: 'AI 自己答完的',
        type: 'line',
        color: cssColor('--ai'),
        // 那天一个人都没来问，画成 0% 会以为 AI 全答不了，所以空着
        data: data.value!.days.map((d) => (d.convs ? d.autoRate : null)),
      },
    ],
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
</script>

<template>
  <PageFrame :desc="`${app.shopName}今天的情况，每 30 秒更新一次`">
    <ErrorNotice v-if="error" :message="error" @retry="run()" />
    <div v-if="loading && !data" v-loading="true" class="first-load" />

    <template v-if="data">
      <FigureStrip :figures="figures" />

      <div class="grid">
        <section class="sheet">
          <h2>AI 自己答完的比例 <span class="muted small">全程没转人工的算，最近 14 天</span></h2>
          <BaseChart :option="rateChart" label="最近 14 天 AI 自己答完的比例" group="overview" />
        </section>
        <section class="sheet">
          <h2>每天花多少 <span class="muted small">最近 14 天</span></h2>
          <BaseChart :option="costChart" label="最近 14 天每天花多少钱" group="overview" />
        </section>

        <section class="sheet">
          <h2>为什么转人工 <span class="muted small">最近 14 天</span></h2>
          <CountBars
            v-if="data.reasons.length"
            :rows="data.reasons.map((r) => ({ label: r.reason, count: r.count }))"
            unit="次"
          />
          <EmptyHint v-else title="还没有转过人工" />
        </section>

        <section class="sheet">
          <h2>超时的工单 <RouterLink to="/tickets" class="small">全部工单</RouterLink></h2>
          <ul v-if="late?.length" class="late">
            <li v-for="ticket in late.slice(0, 8)" :key="ticket.id">
              <RiskTag :risk="ticket.risk" />
              <RouterLink class="ellipsis" :to="{ path: '/tickets', query: { id: ticket.id } }">{{ ticket.title }}</RouterLink>
              <span class="muted small">{{ ticket.agentName ?? '没人接' }}</span>
              <span class="num small">最晚 {{ formatTime(ticket.dueAt) }}</span>
            </li>
          </ul>
          <EmptyHint v-else title="没有超时的" desc="都在期限内" />
        </section>
      </div>
    </template>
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
  margin-top: 16px;
}

h2 {
  display: flex;
  gap: 10px;
  align-items: baseline;
  margin-bottom: 12px;

  a {
    margin-left: auto;
    font-weight: 400;
  }
}

h2 .muted {
  font-weight: 400;
}

.late li {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto auto;
  gap: 12px;
  align-items: center;
  padding: 7px 0;
  border-top: 1px solid var(--line-soft);

  &:first-child {
    border-top: 0;
  }

  a {
    color: var(--ink);
  }

  .num {
    color: var(--high);
  }
}
</style>
