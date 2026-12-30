<script setup lang="ts">
import type { Handoff } from '@/api/types'
import ToneTag from '@/components/ToneTag.vue'

// 前情：接单前后先看这个，不用让顾客从头再说一遍
defineProps<{ handoff: Handoff }>()
</script>

<template>
  <dl>
    <template v-if="handoff.hint">
      <dt>建议先问</dt>
      <dd class="hint plain">{{ handoff.hint }}</dd>
    </template>

    <dt>顾客最后问的</dt>
    <dd class="question plain">{{ handoff.question || '没有记下来' }}</dd>

    <template v-if="handoff.summary">
      <dt>前面聊了什么</dt>
      <dd class="plain">{{ handoff.summary }}</dd>
    </template>

    <template v-if="handoff.tried?.length">
      <dt>AI 试过的回答</dt>
      <dd v-for="(item, i) in handoff.tried" :key="i" class="tried">
        <p class="plain q">{{ item.q }}</p>
        <p class="plain">{{ item.a }}</p>
        <ToneTag v-if="item.feedback === -1" tone="high">顾客点了“没用”</ToneTag>
        <ToneTag v-else-if="item.feedback === 1" tone="ok">顾客点了“有用”</ToneTag>
      </dd>
    </template>
  </dl>
</template>

<style scoped lang="scss">
dl {
  font-size: 13px;
}

dt {
  margin: 14px 0 3px;
  color: var(--ink-3);
  font-size: 12px;

  &:first-child {
    margin-top: 0;
  }
}

.question {
  font-weight: 600;
  font-size: 14px;
}

// 前情也是 AI 整理的，建议用 AI 的颜色标出来
.hint {
  padding: 7px 10px;
  color: var(--ai);
  background: var(--ai-wash);
  border: 1px solid var(--ai-line);
  border-radius: 3px;
}

.tried {
  margin-bottom: 6px;
  padding: 7px 10px;
  background: var(--ai-wash);
  border-radius: 3px;
}

.q {
  color: var(--ink-3);
}
</style>
