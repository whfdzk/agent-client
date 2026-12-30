<script setup>
/** 用名字的第一个字当头像。人工客服固定是蓝色，顾客是茶褐色 */
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, default: '' },
  size: { type: Number, default: 32 },
  agent: Boolean,
})

const firstChar = computed(() => [...(props.name || '').trim()][0]?.toUpperCase() || '客')
</script>

<template>
  <span class="avatar" :class="{ agent }" :style="{ width: `${size}px`, height: `${size}px`, fontSize: `${Math.round(size * 0.44)}px` }">
    {{ firstChar }}
  </span>
</template>

<style lang="scss" scoped>
.avatar {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #7a4b34;
  color: #fff;
  font-weight: 600;
  line-height: 1;
  user-select: none;

  &.agent {
    background: $agent;
  }
}
</style>
