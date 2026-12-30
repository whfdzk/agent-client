<script setup lang="ts">
import { computed } from 'vue'
import { splitSections } from '@/utils/sections'

// 边写边看这篇会切成几块。AI 搜资料时，一次拿到的就是其中一块，不是整篇
const props = defineProps<{ content: string }>()

/** 后端一块最多放 320 个字左右，更长的小节还会再切开 */
const TOO_LONG = 320
const sections = computed(() => splitSections(props.content))
</script>

<template>
  <h2>会切成 <span class="num">{{ sections.length }}</span> 块 <span class="muted small">按小节分</span></h2>
  <ol>
    <li v-for="(section, i) in sections" :key="i">
      <header>
        <b class="num">{{ i + 1 }}</b>
        <h3>{{ section.title || '（没有小节标题）' }}</h3>
        <span class="num" :class="{ long: section.text.length > TOO_LONG }">{{ section.text.length }} 字</span>
      </header>
      <p v-if="section.text" class="plain">{{ section.text }}</p>
      <p v-else class="warn">只有标题没有内容，这一节搜不到</p>
      <p v-if="section.text.length > TOO_LONG" class="warn">这一节比较长，存的时候会再切开，最好自己分成两个小节</p>
    </li>
  </ol>
  <p v-if="!sections.length" class="muted small">左边写了正文，这里就会显示</p>
</template>

<style scoped lang="scss">
h2 {
  margin-bottom: 10px;

  .muted {
    margin-left: 6px;
    font-weight: 400;
  }
}

li {
  margin-bottom: 8px;
  padding: 8px 12px 10px;
  font-size: 13px;
  background: var(--sunk);
  border-radius: 3px;
}

header {
  display: flex;
  gap: 8px;
  align-items: baseline;

  b {
    color: var(--ink-3);
    font-weight: 400;
  }

  span {
    margin-left: auto;
    color: var(--ink-3);
    font-size: 12px;
  }
}

.plain {
  margin-top: 2px;
  color: var(--ink-2);
}

.warn,
.long {
  color: var(--mid) !important;
}
</style>
