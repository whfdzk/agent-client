<script setup lang="ts">
import { computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { agentApi } from '@/api/agent'
import ChatThread from '@/components/chat/ChatThread.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import RiskTag from '@/components/RiskTag.vue'
import TicketStatusTag from '@/components/TicketStatusTag.vue'
import { useRequest } from '@/composables/useRequest'
import { useSessionStore } from '@/stores/session'
import { formatTime } from '@/utils/format'
import RefundPanel from './RefundPanel.vue'
import TicketProgress from './TicketProgress.vue'

// 看一张工单：左边进度，右边整段对话。只看不改，要处理就去工作台
const props = defineProps<{ ticketId: number | null }>()
const emit = defineEmits<{ close: [] }>()

const router = useRouter()
const session = useSessionStore()

const { data, error, loading, run } = useRequest(() => agentApi.ticket(props.ticketId!))

watch(
  () => props.ticketId,
  (id) => {
    data.value = undefined
    if (id !== null) void run()
  },
  { immediate: true },
)

const ticket = computed(() => data.value?.ticket)
/** 没人接的，或者我自己在处理的，可以去工作台接着做 */
const canWork = computed(
  () => ticket.value?.status === 'open' || (ticket.value?.status === 'doing' && ticket.value.agentId === session.user?.id),
)

const goDesk = () => void router.push({ path: '/desk', query: { ticket: props.ticketId } })
</script>

<template>
  <el-drawer :model-value="ticketId !== null" size="min(1000px, 78vw)" @close="emit('close')">
    <template #header>
      <div class="head">
        <span class="muted num">{{ ticketId }} 号工单</span>
        <b class="ellipsis">{{ ticket?.title }}</b>
        <template v-if="ticket">
          <TicketStatusTag :status="ticket.status" />
          <RiskTag :risk="ticket.risk" />
          <el-button v-if="canWork" type="primary" size="small" @click="goDesk">去工作台处理</el-button>
        </template>
      </div>
    </template>

    <div v-loading="loading" class="inner">
      <ErrorNotice v-if="error" class="wide" :message="error" @retry="run()" />
      <template v-if="data && ticket">
        <aside>
          <dl>
            <dt>顾客</dt><dd>{{ ticket.customerName }}</dd>
            <dt>类别</dt><dd>{{ ticket.category }}</dd>
            <dt>为什么转人工</dt><dd>{{ ticket.reason || '—' }}</dd>
            <dt>客服</dt><dd>{{ ticket.agentName || '还没人接' }}</dd>
            <dt>最晚处理完</dt>
            <dd class="num" :class="{ late: ticket.overdue }">{{ formatTime(ticket.dueAt) }}{{ ticket.overdue ? '，超时了' : '' }}</dd>
          </dl>
          <RefundPanel v-if="ticket.refund" :refund="ticket.refund" :can-handle="false" />
          <div v-if="ticket.resolution">
            <h3>怎么解决的</h3>
            <p class="plain small">{{ ticket.resolution }}</p>
          </div>
          <div>
            <h3>进度</h3>
            <TicketProgress :logs="data.logs" />
          </div>
        </aside>
        <ChatThread :messages="data.messages" />
      </template>
    </div>
  </el-drawer>
</template>

<style scoped lang="scss">
.head {
  display: flex;
  gap: 10px;
  align-items: center;
  min-width: 0;
}

.inner {
  display: grid;
  grid-template-rows: minmax(0, 1fr);
  grid-template-columns: 290px minmax(0, 1fr);
  height: 100%;
  background: var(--bg);
}

.wide {
  grid-column: 1 / -1;
  align-self: start;
  margin: 16px;
}

aside {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 16px 18px;
  overflow-y: auto;
  background: var(--surface);
  border-right: 1px solid var(--line);
}

dl {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 4px 14px;
  font-size: 13px;
}

dt {
  color: var(--ink-3);
}

.late {
  color: var(--high);
}

h3 {
  margin-bottom: 6px;
}
</style>
