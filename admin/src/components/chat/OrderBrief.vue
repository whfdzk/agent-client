<script setup lang="ts">
import type { Order } from '@/api/types'
import { formatMoney, formatTime } from '@/utils/format'

// 一张订单。对话里、右栏里都用它
defineProps<{ order: Order }>()
</script>

<template>
  <div class="order">
    <div class="line">
      <strong class="ellipsis">{{ order.productName }} {{ order.model }}</strong>
      <span>{{ order.statusText }}</span>
    </div>
    <div class="line muted num">
      <span class="ellipsis">{{ order.orderNo }}</span>
      <span>{{ formatMoney(order.amount, 2) }}</span>
    </div>
    <p v-if="order.expressNo" class="muted num">{{ order.expressCompany }} {{ order.expressNo }}</p>
    <p v-if="order.expressStep" class="muted">{{ order.expressStep }}</p>
    <p class="muted num">
      付款 {{ formatTime(order.paidAt) }}<template v-if="order.signedAt">，签收 {{ formatTime(order.signedAt) }}</template>
    </p>
  </div>
</template>

<style scoped lang="scss">
.order {
  padding: 8px 10px;
  font-size: 13px;
  line-height: 1.55;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 3px;
}

.line {
  display: flex;
  gap: 12px;
  justify-content: space-between;

  span:last-child {
    flex: none;
  }
}
</style>
