<script setup>
/** 小满：一颗圆滚滚的麦粒，头上顶着两片麦叶。busy 时眼睛往上看，像在想事情 */
defineProps({
  size: { type: Number, default: 32 },
  busy: Boolean,
})
</script>

<template>
  <svg class="xm" :class="{ busy }" :width="size" :height="size" viewBox="0 0 48 48" aria-hidden="true">
    <path class="leaf" d="M24 14C23 7.5 18.5 4 12 4c.3 6.5 4.5 10.3 12 10Z" />
    <path class="leaf two" d="M24 14c-.5-5 3-9.5 9.5-10.5C34.5 9.5 31 13.8 24 14Z" />
    <path class="face" d="M24 12c11 0 18 7.2 18 17 0 9.5-7.5 16-18 16S6 38.5 6 29c0-9.8 7-17 18-17Z" />
    <path class="cheek" d="M10.5 34a3 2 0 1 0 6 0 3 2 0 1 0-6 0ZM31.5 34a3 2 0 1 0 6 0 3 2 0 1 0-6 0Z" />
    <g class="eyes">
      <path d="M15 28a2.2 2.6 0 1 0 4.4 0 2.2 2.6 0 1 0-4.4 0ZM28.6 28a2.2 2.6 0 1 0 4.4 0 2.2 2.6 0 1 0-4.4 0Z" />
    </g>
    <path class="smile" d="M20 34.5c1.2 1.8 2.5 2.5 4 2.5s2.8-.7 4-2.5" />
  </svg>
</template>

<style lang="scss" scoped>
.xm {
  flex: none;
  display: block;
}

.leaf {
  fill: #6f8f3f;

  &.two {
    fill: #90ad56;
  }
}

.face {
  fill: $wheat;
}

.cheek {
  fill: #e79a6b;
}

.eyes {
  fill: $ink;
  transition: transform 0.2s;
}

.smile {
  fill: none;
  stroke: $ink;
  stroke-width: 1.8;
  stroke-linecap: round;
}

.busy .eyes {
  animation: look 2.4s ease-in-out infinite;
}

@keyframes look {
  0%,
  100% {
    transform: translate(-1.5px, -3px);
  }

  50% {
    transform: translate(1.5px, -3px);
  }
}
</style>
