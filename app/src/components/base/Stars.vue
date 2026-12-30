<script setup>
/** 五颗星。给了 editable 就能点 */
import { ref } from 'vue'
import Tap from './Tap'

defineProps({
  value: { type: Number, default: 0 },
  editable: Boolean,
  size: { type: Number, default: 32 },
})
defineEmits(['pick'])

const hover = ref(0) // 鼠标停在第几颗，先亮给他看
const STAR = 'M12 3.5l2.7 5.5 6 .9-4.35 4.25 1 6L12 17.3l-5.35 2.85 1-6L3.3 9.9l6-.9z'
</script>

<template>
  <div class="stars" :aria-label="value ? `${value} 分` : '还没打分'" @mouseleave="hover = 0">
    <component
      :is="editable ? Tap : 'span'"
      v-for="n in 5"
      :key="n"
      class="star"
      :class="{ on: n <= (hover || value) }"
      :aria-label="`${n} 分`"
      @mouseenter="editable && (hover = n)"
      @click="editable && $emit('pick', n)"
    >
      <svg :width="size" :height="size" viewBox="0 0 24 24" aria-hidden="true"><path :d="STAR" /></svg>
    </component>
  </div>
</template>

<style lang="scss" scoped>
.stars {
  display: inline-flex;
}

.star {
  padding: 4px;

  path {
    fill: none;
    stroke: #b79d80;
    stroke-width: 1.5;
    stroke-linejoin: round;
  }

  &.on path {
    fill: #e0a02c;
    stroke: #c0821a;
  }
}
</style>
