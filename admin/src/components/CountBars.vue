<script setup lang="ts">
import { computed } from 'vue'

// 横着的条形排行，“为什么转人工”用它。最长的那条占满，其他的按比例
const props = defineProps<{ rows: { label: string; count: number }[]; unit: string }>()

const max = computed(() => Math.max(1, ...props.rows.map((r) => r.count)))
const total = computed(() => props.rows.reduce((sum, r) => sum + r.count, 0))
</script>

<template>
  <ul>
    <li v-for="row in rows" :key="row.label">
      <span class="label ellipsis" :title="row.label">{{ row.label }}</span>
      <span class="num">{{ row.count }} {{ unit }}，占 {{ Math.round((row.count / (total || 1)) * 100) }}%</span>
      <i :style="{ width: `${(row.count / max) * 100}%` }" />
    </li>
  </ul>
</template>

<style scoped lang="scss">
ul {
  display: grid;
  gap: 10px;
}

li {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 3px 12px;
  font-size: 13px;
}

.num {
  color: var(--ink-3);
}

i {
  grid-column: 1 / -1;
  min-width: 3px;
  height: 6px;
  background: var(--brand);
  border-radius: 0 2px 2px 0;
}
</style>
