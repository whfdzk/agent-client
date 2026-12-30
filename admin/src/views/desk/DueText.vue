<script setup lang="ts">
import { computed } from 'vue'
import { formatDuration } from '@/utils/format'

// 离“最晚处理完”还有多久。过了变红；只剩 5 分钟变黄
const props = defineProps<{ dueAt: number; now: number }>()

const left = computed(() => props.dueAt - props.now)
</script>

<template>
  <span v-if="dueAt" class="num" :class="{ late: left < 0, soon: left >= 0 && left < 300_000 }">
    {{ left < 0 ? `超时 ${formatDuration(-left)}` : `还剩 ${formatDuration(left)}` }}
  </span>
</template>

<style scoped>
.soon {
  color: var(--mid);
}

.late {
  color: var(--high);
  font-weight: 600;
}
</style>
