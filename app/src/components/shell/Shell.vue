<script setup>
/**
 * 每个页面的外框。宽屏：左边一条放导航和以前的咨询。窄屏：底部三个标签。
 * tab 是现在在哪一栏；bar 为 false 时窄屏不放底部标签（从列表点进去的下一层页面）。
 */
import { keyboardOpen, wide } from '../../utils/layout'
import SideRail from './SideRail.vue'
import TabBar from './TabBar.vue'

defineProps({
  tab: { type: String, required: true },
  convId: { type: Number, default: 0 }, // 正在看以前的哪一次咨询
  bar: { type: Boolean, default: true },
})
</script>

<template>
  <div class="shell" :class="{ wide }">
    <SideRail v-if="wide" :tab="tab" :conv-id="convId" />
    <div class="main"><slot /></div>
    <TabBar v-if="!wide && bar && !keyboardOpen" :tab="tab" />
  </div>
</template>

<style lang="scss" scoped>
.shell {
  display: flex;
  flex-direction: column;
  height: 100vh;
  height: 100dvh; // 手机浏览器的地址栏会伸缩，dvh 是真正看得见的高度
  overflow: hidden;
  background: $bg;

  &.wide {
    flex-direction: row;
  }
}

.main {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}
</style>
