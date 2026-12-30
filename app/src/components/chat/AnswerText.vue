<script setup>
/** AI 的回答：一行一行画，正文里的 [1] 画成能点的角标 */
import { computed } from 'vue'
import { splitAnswer } from '../../utils/answer'
import Tap from '../base/Tap'

const props = defineProps({
  text: { type: String, default: '' },
  cites: { type: Array, default: () => [] },
  now: { type: Number, default: 0 }, // 右边正开着第几个出处的原文
  typing: Boolean, // 还在出字，末尾要有光标
})
defineEmits(['open'])

const lines = computed(() => splitAnswer(props.text, props.cites))
</script>

<template>
  <div class="answer said">
    <p v-for="(line, i) in lines" :key="i" :class="{ item: line.mark }">
      <span v-if="line.mark" class="mark num">{{ line.mark }}</span>
      <template v-for="(p, j) in line.parts" :key="j">
        <Tap v-if="p.cite" class="cite num" :class="{ on: p.n === now }" :title="`看出处：${p.cite.title}`" :aria-label="`第 ${p.n} 个出处，${p.cite.title}`" @click="$emit('open', p.n)">{{ p.n }}</Tap>
        <span v-else-if="p.n" class="cite idle num">{{ p.n }}</span>
        <b v-else-if="p.bold">{{ p.text }}</b>
        <template v-else>{{ p.text }}</template>
      </template>
      <i v-if="typing && i === lines.length - 1" class="caret" />
    </p>
  </div>
</template>

<style lang="scss" scoped>
.answer {
  font-size: 16px;
  line-height: 1.75;

  p + p {
    margin-top: 8px;
  }

  p.item + p.item {
    margin-top: 4px;
  }
}

/* 第一条、第二条这种，换行后和上一行的字对齐 */
.item {
  position: relative;
  padding-left: 1.7em;
}

.mark {
  position: absolute;
  left: 0;
  color: $primary-dark;
  font-weight: 600;
}

/* 角标：看着是个小数字，能点的范围比看到的大一圈，手指才点得准 */
.cite {
  position: relative;
  display: inline-block;
  min-width: 18px;
  height: 18px;
  margin: 0 3px;
  padding: 0 4px;
  border-radius: 3px;
  background: $primary-soft;
  color: $primary-dark;
  font-size: 12px;
  font-weight: 700;
  line-height: 18px;
  text-align: center;
  vertical-align: 2px;
  white-space: nowrap;

  &::after {
    content: '';
    position: absolute;
    inset: -8px -5px;
  }

  &:hover,
  &.on {
    background: $primary;
    color: #fff;
  }

  &.idle {
    background: $side;
    color: $ink-3;
  }
}

.caret {
  display: inline-block;
  width: 2px;
  height: 17px;
  margin-left: 2px;
  background: $primary;
  vertical-align: -3px;
  animation: blink 1s steps(2, start) infinite;
}

@keyframes blink {
  to {
    visibility: hidden;
  }
}
</style>
