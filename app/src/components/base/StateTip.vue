<script setup>
/** 加载中、没有内容、出错，三种情况共用的提示。没有内容时可以在插槽里放一幅小画 */
import SvgIcon from './SvgIcon.vue'
import Tap from './Tap'

defineProps({
  loading: Boolean,
  text: { type: String, default: '' },
  action: { type: String, default: '' }, // 按钮上的字，不给就没有按钮
})
defineEmits(['action'])
</script>

<template>
  <div class="tip">
    <SvgIcon v-if="loading" name="loading" class="spin" :size="22" />
    <slot />
    <span v-if="text">{{ text }}</span>
    <Tap v-if="action" class="btn" @click="$emit('action')">{{ action }}</Tap>
  </div>
</template>

<style lang="scss" scoped>
.tip {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
  padding: 56px 24px;
  color: $ink-2;
  text-align: center;
}
</style>
