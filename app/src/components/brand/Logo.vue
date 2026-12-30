<script setup>
/** 迅答的标志：柜台上的服务铃。按一下，就有人应一声 */
defineProps({
  size: { type: Number, default: 30 },
  light: Boolean, // 放在深色底上时用浅色的
})
</script>

<template>
  <svg class="logo" :class="{ light }" :width="size" :height="size" viewBox="0 0 48 48" aria-hidden="true">
    <path class="fill" d="M8 33a14.5 14.5 0 0 1 29 0Z" />
    <path class="fill" d="M5 36h35v5a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2Z" />
    <path class="line" d="M22.5 18.5v-4.5M18 13h9" />
    <path class="line echo" d="M34 14.5a14 14 0 0 1 6.5 8.5M37.5 7.5A22 22 0 0 1 46 18" />
  </svg>
</template>

<style lang="scss" scoped>
.logo {
  flex: none;
  display: block;
}

.fill {
  fill: $primary;
}

.line {
  fill: none;
  stroke: $primary;
  stroke-width: 3.4;
  stroke-linecap: round;
}

.echo {
  stroke: #d98a4e;
}

.light {
  .fill {
    fill: #fff;
  }

  .line {
    stroke: #fff;
  }

  .echo {
    stroke: $wheat;
  }
}
</style>
