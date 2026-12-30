<script setup>
/** 工单进度的时间线，最新的在最上面 */
import { computed } from 'vue'
import { fullTime } from '../../utils/format'

const props = defineProps({ logs: { type: Array, required: true } })

const newestFirst = computed(() => [...props.logs].reverse())
</script>

<template>
  <div class="logs">
    <div v-for="(log, i) in newestFirst" :key="i" class="log" :class="{ latest: i === 0 }">
      <i class="bead" />
      <p class="said">{{ log.text }}</p>
      <span class="by num">{{ fullTime(log.at) }} · {{ log.actor }}</span>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.log {
  position: relative;
  padding: 0 0 20px 24px;
  color: $ink-2;

  // 两颗珠子之间的线，最后一颗下面没有
  &:not(:last-child)::before {
    content: '';
    position: absolute;
    top: 14px;
    bottom: -4px;
    left: 5px;
    width: 2px;
    background: $line;
  }

  &:last-child {
    padding-bottom: 0;
  }
}

.bead {
  position: absolute;
  top: 6px;
  left: 0;
  box-sizing: border-box;
  width: 12px;
  height: 12px;
  border: 2px solid #cdbba3;
  border-radius: 50%;
  background: $paper;
}

.latest {
  color: $ink;
  font-weight: 600;

  .bead {
    border-color: $primary;
    background: $primary;
  }
}

.by {
  color: $ink-3;
  font-size: 13px;
  font-weight: 400;
}
</style>
