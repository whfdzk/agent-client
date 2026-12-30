<script setup lang="ts">
import { computed, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { agentApi, type TicketFilters } from '@/api/agent'
import type { Ticket } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import ListPager from '@/components/ListPager.vue'
import PageFrame from '@/components/PageFrame.vue'
import PickOne from '@/components/PickOne.vue'
import RiskTag from '@/components/RiskTag.vue'
import SearchBox from '@/components/SearchBox.vue'
import TicketDrawer from '@/components/ticket/TicketDrawer.vue'
import TicketStatusTag from '@/components/TicketStatusTag.vue'
import { usePagedList } from '@/composables/usePagedList'
import { formatDuration, formatTime } from '@/utils/format'

const filters = reactive<TicketFilters>({ status: undefined, risk: undefined, mine: false })
const { pager, keyword, list, total, loading, error, search, reload } = usePagedList(agentApi.tickets, filters)

const STATUS = [
  { value: undefined, label: '全部' },
  { value: 'open' as const, label: '没人接' },
  { value: 'doing' as const, label: '处理中' },
  { value: 'done' as const, label: '已解决' },
]
const RISKS = [
  { value: undefined, label: '全部风险' },
  { value: 'high' as const, label: '高' },
  { value: 'mid' as const, label: '中' },
  { value: 'low' as const, label: '普通' },
]

// 看的是哪一张写在地址里，别的页面用 /tickets?id=31 就能直接打开它
const route = useRoute()
const router = useRouter()
const openedId = computed(() => Number(route.query.id) || null)
const open = (id?: number) => void router.replace({ query: { id } })

/** 解决了的写用了多久，没解决的写最晚什么时候 */
const timing = (t: Ticket) => (t.doneAt ? `用了 ${formatDuration(t.doneAt - t.createdAt)}` : formatTime(t.dueAt))
</script>

<template>
  <PageFrame desc="点一行看进度和整段对话">
    <template #tools>
      <el-checkbox v-model="filters.mine">只看我接的</el-checkbox>
      <PickOne v-model="filters.risk" label="风险" :options="RISKS" />
      <PickOne v-model="filters.status" label="状态" :options="STATUS" />
      <SearchBox v-model="keyword" placeholder="搜标题" @search="search" />
    </template>

    <ErrorNotice v-if="error" :message="error" @retry="reload()" />
    <div class="sheet">
      <el-table v-loading="loading" class="is-clickable" :data="list" @row-click="(row) => open(row.id)">
        <el-table-column label="编号" prop="id" width="72" />
        <el-table-column label="风险" width="82">
          <template #default="{ row }"><RiskTag :risk="row.risk" /></template>
        </el-table-column>
        <el-table-column label="问的是什么" min-width="230" show-overflow-tooltip>
          <template #default="{ row }">
            <button type="button" class="text-btn title">{{ row.title }}</button>
          </template>
        </el-table-column>
        <el-table-column label="类别" prop="category" width="70" />
        <el-table-column label="为什么转人工" prop="reason" min-width="150" show-overflow-tooltip />
        <el-table-column label="顾客" prop="customerName" width="100" show-overflow-tooltip />
        <el-table-column label="状态" width="86">
          <template #default="{ row }"><TicketStatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="客服" width="100" show-overflow-tooltip>
          <template #default="{ row }">{{ row.agentName ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="提交" width="112">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="最晚处理完" width="150">
          <template #default="{ row }">
            <span :class="{ late: row.overdue }">{{ timing(row as Ticket) }}{{ row.overdue && !row.doneAt ? ' 超时' : '' }}</span>
          </template>
        </el-table-column>
        <template #empty><EmptyHint title="没有这样的工单" desc="换个条件看看" /></template>
      </el-table>
      <ListPager v-model:page="pager.page" v-model:size="pager.size" :total="total" unit="张" />
    </div>

    <TicketDrawer :ticket-id="openedId" @close="open()" />
  </PageFrame>
</template>

<style scoped>
.title {
  color: var(--ink);
  text-align: left;
}

.late {
  color: var(--high);
}
</style>
