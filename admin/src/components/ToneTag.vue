<script setup lang="ts">
// 小标签。颜色的意思全站一致：high 朱红，mid 赭黄，ok 绿，brand 靛蓝，ai 青，plain 灰
defineProps<{ tone: 'high' | 'mid' | 'ok' | 'brand' | 'ai' | 'plain'; solid?: boolean }>()
</script>

<template>
  <span class="tag" :class="[tone, { solid }]"><slot /></span>
</template>

<style scoped lang="scss">
.tag {
  display: inline-block;
  flex: none;
  padding: 0 6px;
  font-size: 12px;
  line-height: 19px;
  white-space: nowrap;
  border-radius: 3px;
}

.high {
  color: var(--high);
  background: var(--high-wash);

  &.solid {
    color: #fff;
    background: var(--high);
  }
}

.mid {
  color: var(--mid);
  background: var(--mid-wash);
}

.ok {
  color: var(--ok);
  background: var(--ok-wash);
}

.brand {
  color: var(--brand);
  background: var(--brand-wash);

  &.solid {
    color: #fff;
    background: var(--brand);
  }
}

.ai {
  color: var(--ai);
  background: var(--ai-wash);

  &.solid {
    color: #fff;
    background: var(--ai);
  }
}

.plain {
  color: var(--ink-2);
  background: var(--sunk);
}
</style>
