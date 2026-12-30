<script setup lang="ts">
// 没有数据时显示的，画的是标志的那对引号，中间空着。title 说现在是什么情况，desc 说接下来可以做什么
defineProps<{ title: string; desc?: string }>()
</script>

<template>
  <div class="empty">
    <svg width="54" height="40" viewBox="0 0 54 40" fill="none" stroke="#B4BFD4" stroke-width="3" aria-hidden="true">
      <path d="M3 18V3h14M51 22v15H37" />
    </svg>
    <strong>{{ title }}</strong>
    <p v-if="desc">{{ desc }}</p>
    <slot />
  </div>
</template>

<style scoped lang="scss">
.empty {
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: center;
  padding: 28px 20px;
  color: var(--ink-3);
  font-size: 13px;
  line-height: 1.6;
  text-align: center;
}

strong {
  margin-top: 10px;
  color: var(--ink-2);
  font-weight: 600;
  font-size: 14px;
}
</style>
