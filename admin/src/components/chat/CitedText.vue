<script setup lang="ts">
import { computed } from 'vue'
import type { Citation } from '@/api/types'

// AI 的回答里写着 [1] 的地方变成一个小按钮，点了去看那条出处。
// 这里是把文字拆成一段一段分别显示，没有拼成网页代码再塞进去：
// 顾客和模型写的字都不可信，万一里面夹着 <script>，拼进页面就会真的跑起来。
const props = defineProps<{ text: string; citations?: Citation[] }>()
defineEmits<{ cite: [n: number] }>()

const parts = computed(() =>
  // 带括号的正则拆出来，奇数位正好是括号里的数字
  props.text.split(/\[(\d{1,2})\]/).map((value, i) => {
    const n = i % 2 ? Number(value) : 0
    const source = props.citations?.find((c) => c.n === n)
    // 对不上出处的数字原样写回去，说不定顾客自己就打了个 [1]
    return { value: i % 2 && !source ? `[${value}]` : value, source }
  }),
)
</script>

<template>
  <span class="plain">
    <template v-for="(part, i) in parts" :key="i">
      <button
        v-if="part.source"
        type="button"
        class="cite num"
        :title="`出处：${part.source.title}`"
        @click="$emit('cite', part.source.n)"
      >{{ part.source.n }}</button>
      <template v-else>{{ part.value }}</template>
    </template>
  </span>
</template>

<style scoped>
.cite {
  min-width: 17px;
  margin: 0 2px;
  padding: 0 4px;
  color: var(--ai);
  font-size: 11px;
  line-height: 16px;
  vertical-align: 2px;
  background: var(--surface);
  border: 1px solid var(--ai-line);
  border-radius: 3px;
  cursor: pointer;
}

.cite:hover {
  color: #fff;
  background: var(--ai);
}
</style>
