<script setup>
/** 商品的小画。按商品名里的字挑一幅，认不出来的画一个通用的 */
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, default: '' },
  size: { type: Number, default: 64 },
  bare: Boolean, // 不要底色，摆在货架上时用
})

// 每样东西由几块色块拼成：[样式名, path]。body 机身，part 深色部件，glass 玻璃，line 线条
const SHAPES = {
  fryer: [
    ['body', 'M16 14a6 6 0 0 1 6-6h20a6 6 0 0 1 6 6v34a5 5 0 0 1-5 5H21a5 5 0 0 1-5-5Z'],
    ['part', 'M20 27h24v18H20Z'],
    ['line', 'M26 36h12M24 16h8M38 16h2'],
  ],
  cooker: [
    ['body', 'M10 26h44v20a7 7 0 0 1-7 7H17a7 7 0 0 1-7-7Z'],
    ['part', 'M12 24a20 13 0 0 1 40 0Z'],
    ['line', 'M28 9h8M24 41h16'],
  ],
  kettle: [
    ['body', 'M20 18h22l5 30a4 4 0 0 1-4 5H19a4 4 0 0 1-4-5Z'],
    ['part', 'M22 11h18v5H22ZM14 24l-7-5 9-1Z'],
    ['line', 'M44 22c9 0 11 4 11 10s-4 9-8 9'],
  ],
  blender: [
    ['glass', 'M20 10h26l-4 26H24Z'],
    ['part', 'M19 6h28v5H19Z'],
    ['body', 'M21 37h24l4 13a3 3 0 0 1-3 4H20a3 3 0 0 1-3-4Z'],
    ['line', 'M33 45h.01M27 26l12-3'],
  ],
  oven: [
    ['body', 'M7 16a4 4 0 0 1 4-4h42a4 4 0 0 1 4 4v30a4 4 0 0 1-4 4H11a4 4 0 0 1-4-4Z'],
    ['glass', 'M13 20h27v22H13Z'],
    ['line', 'M48 21h.01M48 30h.01M48 39h.01M13 35h27'],
  ],
  fan: [
    ['glass', 'M32 6a18 18 0 1 0 0 36 18 18 0 0 0 0-36Z'],
    ['body', 'M32 24c-2-9 2-14 7-13 4 1 3 8-7 13ZM32 24c9 3 11 9 8 12-3 3-9-2-8-12ZM32 24c-7 6-14 5-14 0s7-5 14 0Z'],
    ['part', 'M30 42h4v9h10v4H20v-4h10Z'],
  ],
  mist: [
    ['body', 'M18 30a14 14 0 0 1 28 0v18a5 5 0 0 1-5 5H23a5 5 0 0 1-5-5Z'],
    ['part', 'M18 42h28v6a5 5 0 0 1-5 5H23a5 5 0 0 1-5-5Z'],
    ['line', 'M32 11c-3-3 3-4 0-7M24 13c-3-2 1-4-1-6M40 13c3-2-1-4 1-6'],
  ],
  vacuum: [
    ['part', 'M12 50h24v5H12Z'],
    ['line', 'M24 50 42 12'],
    ['body', 'M35 9l15 7-8 18-13-6Z'],
    ['glass', 'M38 26l-9 18 7 3 9-18Z'],
  ],
  dryer: [
    ['body', 'M10 14h28a12 12 0 0 1 0 24H18L10 34Z'],
    ['part', 'M30 38h11l3 17h-9ZM6 13h5v22H6Z'],
    ['line', 'M38 26h.01'],
  ],
  robot: [
    ['body', 'M32 12a21 21 0 1 0 0 42 21 21 0 0 0 0-42Z'],
    ['part', 'M12 28a21 21 0 0 1 40 0Z'],
    ['glass', 'M32 27a7 7 0 1 0 0 14 7 7 0 0 0 0-14Z'],
    ['line', 'M27 47h10'],
  ],
  steamer: [
    ['body', 'M12 14h34a5 5 0 0 1 5 5v8a5 5 0 0 1-5 5H34l-4 21H19l3-21H12Z'],
    ['part', 'M7 11h6v24H7Z'],
    ['line', 'M29 23h12M26 40h3'],
  ],
  stove: [
    ['body', 'M6 22h52v24a4 4 0 0 1-4 4H10a4 4 0 0 1-4-4Z'],
    ['part', 'M10 14h44l4 22H6Z'],
    ['glass', 'M32 19c-9 0-15 3-15 6.500s6 6.500 15 6.500 15-3 15-6.500S41 19 32 19Z'],
    ['line', 'M15 43h.01M22 43h.01M40 43h9'],
  ],
  other: [
    ['body', 'M12 16a5 5 0 0 1 5-5h30a5 5 0 0 1 5 5v32a5 5 0 0 1-5 5H17a5 5 0 0 1-5-5Z'],
    ['glass', 'M32 20a11 11 0 1 0 0 22 11 11 0 0 0 0-22Z'],
    ['line', 'M32 26v5l4 3M20 48h24'],
  ],
}

// 从上往下比，先对上的算
const WORDS = [
  ['炸锅', 'fryer'],
  ['扫地', 'robot'],
  ['挂烫', 'steamer'],
  ['电磁炉', 'stove'],
  ['壶', 'kettle'],
  [/煲|电火锅|压力锅|蒸锅|煮锅|炖锅|饭锅/, 'cooker'],
  [/破壁|豆浆|榨汁|料理|搅拌|咖啡/, 'blender'],
  [/烤箱|微波|蒸箱|面包机|烤/, 'oven'],
  [/风扇|循环扇|暖风/, 'fan'],
  [/加湿|香薰|净化/, 'mist'],
  [/吸尘|洗地|拖把|除螨/, 'vacuum'],
  ['吹风', 'dryer'],
]

const shape = computed(() => SHAPES[WORDS.find(([w]) => props.name.match(w))?.[1] || 'other'])
</script>

<template>
  <div class="pic" :class="{ bare }" :style="{ width: `${size}px`, height: `${size}px` }">
    <svg :width="bare ? '100%' : '78%'" :height="bare ? '100%' : '78%'" viewBox="0 0 64 64" aria-hidden="true">
      <path v-for="[kind, d] in shape" :key="d" :class="kind" :d="d" />
    </svg>
  </div>
</template>

<style lang="scss" scoped>
.pic {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
  background: #efe3d2;

  &.bare {
    background: none;
  }
}

.body {
  fill: #d98a5f;
}

.part {
  fill: #6a4634;
}

.glass {
  fill: #fff6e6;
  stroke: #b98f6d;
  stroke-width: 1.5;
}

.line {
  fill: none;
  stroke: #40291d;
  stroke-width: 2.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
</style>
