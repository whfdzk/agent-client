<script setup lang="ts">
import { agentApi } from '@/api/agent'
import type { Ticket, TicketRefund } from '@/api/types'
import ToneTag from '@/components/ToneTag.vue'
import { useAction } from '@/composables/useAction'
import { askReason } from '@/utils/confirm'
import { formatMoney } from '@/utils/format'
import { REFUND_STATUS_LABEL } from '@/utils/labels'

// 退款申请单。AI 只能帮顾客填好，钱退不退永远是客服点的
const props = defineProps<{ refund: TicketRefund; canHandle: boolean }>()
const emit = defineEmits<{ handled: [ticket: Ticket] }>()

const TONE = { pending: 'mid', approved: 'ok', rejected: 'plain' } as const

const { busyKey, act } = useAction()

async function approve() {
  const note = await askReason({
    title: `同意退款 ${formatMoney(props.refund.amount, 2)}？`,
    message: `${props.refund.productName}，订单 ${props.refund.orderNo}。同意以后钱会退给顾客，不能撤回，工单也一起结掉。`,
    confirmText: '同意退款',
    placeholder: '想对顾客说的话，可以不写',
    optional: true,
  })
  if (note === null) return
  await act('approve', async () => emit('handled', await agentApi.approveRefund(props.refund.id, note)), '已同意退款')
}

async function reject() {
  const note = await askReason({
    title: '拒绝这笔退款？',
    message: '理由顾客看得到，写清楚为什么不能退、还可以怎么办。',
    confirmText: '拒绝退款',
    placeholder: '例如：签收超过 7 天，不在无理由退货范围内，可以走保修',
    danger: true,
  })
  if (note === null) return
  await act('reject', async () => emit('handled', await agentApi.rejectRefund(props.refund.id, note)), '已拒绝，理由发给顾客了')
}
</script>

<template>
  <section :class="{ pending: refund.status === 'pending' }">
    <header>
      <h3>退款申请</h3>
      <ToneTag :tone="TONE[refund.status]">{{ REFUND_STATUS_LABEL[refund.status] }}</ToneTag>
      <strong class="num">{{ formatMoney(refund.amount, 2) }}</strong>
    </header>
    <p>{{ refund.productName }} <span class="muted num">{{ refund.orderNo }}</span></p>
    <p class="plain">理由：{{ refund.reason }}</p>
    <p v-if="refund.handleNote" class="plain">答复：{{ refund.handleNote }}</p>

    <div v-if="refund.status === 'pending' && canHandle" class="buttons">
      <el-button type="primary" :loading="busyKey === 'approve'" @click="approve">同意退款</el-button>
      <el-button :loading="busyKey === 'reject'" @click="reject">拒绝</el-button>
    </div>
    <p v-else-if="refund.status === 'pending'" class="muted">接单以后才能处理</p>
  </section>
</template>

<style scoped lang="scss">
section {
  padding: 10px 12px;
  font-size: 13px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 4px;

  &.pending {
    background: var(--mid-wash);
    border-color: var(--mid-line);
  }
}

header {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 4px;

  strong {
    margin-left: auto;
    font-size: 17px;
  }
}

.buttons {
  display: flex;
  margin-top: 10px;

  .el-button {
    flex: 1;
  }
}
</style>
