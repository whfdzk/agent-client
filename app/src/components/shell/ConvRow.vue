<script setup>
/** 以前的一次咨询。compact 是左边一条里的窄样子 */
import { computed } from 'vue'
import { shortTime } from '../../utils/format'
import Tap from '../base/Tap'

const props = defineProps({
  conv: { type: Object, required: true },
  compact: Boolean,
  on: Boolean,
})

const by = computed(() => (props.conv.agentName ? `${props.conv.agentName} 处理过` : '小满答的'))
</script>

<template>
  <Tap class="row" :class="{ compact, on }">
    <span class="title ellipsis">{{ conv.title || conv.lastText }}</span>
    <span v-if="!compact" class="last ellipsis">{{ conv.lastText }}</span>
    <span class="meta">
      <span class="ellipsis">{{ by }}</span>
      <span class="num time">{{ shortTime(conv.lastAt || conv.createdAt) }}</span>
    </span>
  </Tap>
</template>

<style lang="scss" scoped>
.row {
  flex-direction: column;
  align-items: stretch;
  gap: 2px;
  box-sizing: border-box;
  width: 100%;
  padding: 14px 16px;
  border-bottom: 1px solid $line;
  text-align: left;

  &:hover {
    background: $hover;
  }

  &.compact {
    gap: 0;
    padding: 7px 12px;
    border: 0;
    border-radius: $radius;

    .title {
      font-size: 14px;
      font-weight: 400;
    }

    .meta {
      font-size: 12px;
    }

    &:hover {
      background: #eadfce;
    }

    &.on {
      background: #e8d8c2;
    }
  }
}

.title {
  font-size: 16px;
  font-weight: 600;
}

.last {
  color: $ink-2;
  font-size: 14px;
}

.meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  color: $ink-3;
  font-size: 13px;
}

.time {
  flex: none;
}

.compact .meta {
  color: $ink-2;
}
</style>
