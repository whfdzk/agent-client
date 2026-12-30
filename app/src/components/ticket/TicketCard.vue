<script setup>
/** 工单列表里的一张，像小票：上面是什么事，虚线下面是到哪一步了 */
import { computed } from 'vue'
import { fullTime, shortTime } from '../../utils/format'
import Tap from '../base/Tap'
import { REFUND_STATUS, TICKET_STATUS } from './ticket-text'

const props = defineProps({ ticket: { type: Object, required: true } })

const line = computed(() => {
  const t = props.ticket
  if (t.status === 'done') return t.resolution || '已经处理完了'
  if (t.overdue) return '比说好的时间晚了，客服会优先处理'
  const who = t.status === 'doing' && t.agentName ? `${t.agentName} 在处理，` : ''
  return t.dueAt ? `${who}最晚 ${fullTime(t.dueAt)} 前处理好` : `${who}有进展会告诉你`
})
</script>

<template>
  <Tap class="card ticket">
    <span class="top">
      <span class="tag" :class="TICKET_STATUS[ticket.status]?.tone">{{ TICKET_STATUS[ticket.status]?.text }}</span>
      <span class="kind">{{ ticket.category }}</span>
      <span class="time num">{{ shortTime(ticket.createdAt) }}</span>
    </span>
    <span class="title">{{ ticket.title }}</span>
    <span v-if="ticket.refund" class="refund">
      {{ ticket.refund.productName }}<span class="tag" :class="REFUND_STATUS[ticket.refund.status]?.tone">{{ REFUND_STATUS[ticket.refund.status]?.text }}</span>
    </span>
    <span class="line">{{ line }}</span>
  </Tap>
</template>

<style lang="scss" scoped>
.ticket {
  flex-direction: column;
  align-items: stretch;
  box-sizing: border-box;
  width: 100%;
  padding: 14px 16px 12px;
  text-align: left;

  &:hover {
    border-color: #cdb394;
  }
}

.top {
  display: flex;
  align-items: center;
  gap: 8px;
}

.kind,
.time {
  color: $ink-3;
  font-size: 13px;
}

.time {
  margin-left: auto;
}

.title {
  margin-top: 8px;
  font-size: 16px;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.refund {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
  font-size: 14px;
}

.line {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 10px;
  padding-top: 9px;
  border-top: 1px dashed #d6c5ae;
  color: $ink-2;
  font-size: 14px;
  overflow-wrap: anywhere;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
</style>
