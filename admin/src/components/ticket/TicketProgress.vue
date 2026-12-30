<script setup lang="ts">
import type { TicketLog } from '@/api/types'
import { formatTime } from '@/utils/format'

// 工单走到哪一步了，最早的在上面
defineProps<{ logs: TicketLog[] }>()
</script>

<template>
  <ol>
    <li v-for="(log, i) in logs" :key="i">
      <time class="num">{{ formatTime(log.at) }}</time>
      <p><b>{{ log.actor }}</b> {{ log.text }}</p>
    </li>
  </ol>
</template>

<style scoped lang="scss">
li {
  position: relative;
  padding: 0 0 12px 16px;
  font-size: 13px;

  &::before {
    position: absolute;
    top: 7px;
    left: 0;
    width: 7px;
    height: 7px;
    background: var(--brand);
    content: '';
  }

  &:not(:last-child)::after {
    position: absolute;
    top: 14px;
    bottom: -7px;
    left: 3px;
    width: 1px;
    background: var(--brand-line);
    content: '';
  }
}

time {
  color: var(--ink-3);
  font-size: 12px;
}

b {
  font-weight: 600;
}
</style>
