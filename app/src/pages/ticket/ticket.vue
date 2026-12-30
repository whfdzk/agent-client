<script setup>
/** 一张工单的进度 */
import { ref, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { api } from '../../api'
import StateTip from '../../components/base/StateTip.vue'
import SvgIcon from '../../components/base/SvgIcon.vue'
import Tap from '../../components/base/Tap'
import PageFrame from '../../components/shell/PageFrame.vue'
import TicketSteps from '../../components/ticket/TicketSteps.vue'
import { REFUND_STATUS, TICKET_STATUS } from '../../components/ticket/ticket-text'
import { session } from '../../store/session'
import { tickets } from '../../store/tickets'
import { fullTime, money } from '../../utils/format'
import { goLogin, openConv } from '../../utils/nav'
import { usePageActive } from '../../utils/page'

let id = 0
const ticket = ref(null)
const logs = ref([])
const error = ref('')

onLoad((query) => {
  if (!session.token) return goLogin()
  id = Number(query.id)
})
usePageActive(load)

async function load() {
  error.value = ''
  try {
    const d = await api.ticket(id)
    ticket.value = d.ticket
    logs.value = d.logs
  } catch (e) {
    error.value = e.message
  }
}

// 正看着的时候有了进展，马上刷新
watch(
  () => tickets.changed,
  (c) => c.id === id && load(),
)
</script>

<template>
  <PageFrame v-if="session.token" title="工单进度" tab="tickets" back="tickets" deep>
    <div v-if="ticket" class="page">
      <div class="top">
        <span class="tag" :class="TICKET_STATUS[ticket.status]?.tone">{{ TICKET_STATUS[ticket.status]?.text }}</span>
        <span class="kind num">{{ ticket.category }}，{{ fullTime(ticket.createdAt) }} 提交</span>
      </div>
      <h2>{{ ticket.title }}</h2>
      <p v-if="ticket.status !== 'done'" class="due">
        <template v-if="ticket.overdue">比说好的时间晚了，客服会优先处理。</template>
        <template v-else>{{ ticket.agentName ? `${ticket.agentName} 在处理` : '等客服接手' }}<template v-if="ticket.dueAt">，最晚 {{ fullTime(ticket.dueAt) }} 前处理好</template>。</template>
      </p>

      <div v-if="ticket.status === 'done' && ticket.resolution" class="answer">
        <b>怎么解决的</b>
        <p class="said">{{ ticket.resolution }}</p>
      </div>

      <div v-if="ticket.refund" class="card refund">
        <div class="line">
          <b>退款</b>
          <span class="tag" :class="REFUND_STATUS[ticket.refund.status]?.tone">{{ REFUND_STATUS[ticket.refund.status]?.text }}</span>
          <b class="sum num">{{ money(ticket.refund.amount) }}</b>
        </div>
        <p class="num">{{ ticket.refund.productName }}，订单 {{ ticket.refund.orderNo }}</p>
        <p class="said">你写的原因：{{ ticket.refund.reason }}</p>
        <p v-if="ticket.refund.handleNote" class="said">客服说：{{ ticket.refund.handleNote }}</p>
      </div>

      <h3>处理进度</h3>
      <TicketSteps v-if="logs.length" :logs="logs" />
      <p v-else class="due">还没有进展。</p>

      <Tap v-if="ticket.convId" class="btn talk" @click="openConv(ticket.convId)"><SvgIcon name="chat" :size="19" />看那次对话</Tap>
    </div>
    <StateTip v-else-if="error" :text="error" action="再试一次" @action="load" />
    <StateTip v-else loading text="正在取进度" />
  </PageFrame>
</template>

<style lang="scss" scoped>
.top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.kind {
  color: $ink-3;
  font-size: 14px;
}

h2 {
  margin-top: 10px;
  font-size: 20px;
  font-weight: 700;
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.due {
  margin-top: 4px;
  color: $ink-2;
}

.answer {
  margin-top: 18px;
  padding: 13px 16px;
  border-radius: $radius;
  background: $agent-soft;

  b {
    color: $agent;
  }

  p {
    margin-top: 2px;
    line-height: 1.7;
  }
}

.refund {
  margin-top: 18px;
  padding: 13px 16px;
  font-size: 14px;

  p {
    margin-top: 5px;
  }
}

.line {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
}

.sum {
  margin-left: auto;
  color: $primary-dark;
}

h3 {
  margin: 28px 0 14px;
  font-size: 16px;
  font-weight: 700;
}

.talk {
  margin-top: 26px;
}
</style>
