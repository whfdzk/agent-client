<script setup lang="ts">
import type { Citation } from '@/api/types'

// 出处列表。点一条展开原文，opened 记着展开的是第几条
defineProps<{ citations: Citation[] }>()
const opened = defineModel<number | null>('opened', { default: null })
</script>

<template>
  <ul>
    <li v-for="c in citations" :key="c.n">
      <button type="button" :aria-expanded="opened === c.n" @click="opened = opened === c.n ? null : c.n">
        <b class="num">{{ c.n }}</b>
        <span class="ellipsis">{{ c.title }}<template v-if="c.section"> · {{ c.section }}</template></span>
      </button>
      <blockquote v-if="opened === c.n" class="plain">{{ c.snippet }}</blockquote>
    </li>
  </ul>
</template>

<style scoped lang="scss">
ul {
  font-size: 12px;
}

button {
  display: flex;
  gap: 6px;
  align-items: center;
  max-width: 100%;
  padding: 2px 0;
  color: var(--ai);
  text-align: left;
  background: none;
  border: 0;
  cursor: pointer;

  &:hover span {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
}

b {
  flex: none;
  min-width: 17px;
  padding: 0 4px;
  font-weight: 400;
  font-size: 11px;
  line-height: 15px;
  text-align: center;
  background: var(--surface);
  border: 1px solid var(--ai-line);
  border-radius: 3px;
}

blockquote {
  margin: 2px 0 6px;
  padding: 6px 10px;
  color: var(--ink-2);
  font-size: 13px;
  background: var(--surface);
  border-left: 2px solid var(--ai);
}
</style>
