<script setup>
/** 小满正在说的话。先说自己在干什么，再一段段出字。说完会被真正的消息换掉 */
import { computed } from 'vue'
import { hideHalfMark } from '../../utils/answer'
import SvgIcon from '../base/SvgIcon.vue'
import AnswerText from './AnswerText.vue'
import Paper from './Paper.vue'
import Speaker from './Speaker.vue'

const props = defineProps({ stream: { type: Object, required: true } })

// 中途才连上的，前面的字没收到，不显示半句话
const text = computed(() => (props.stream.partial ? '' : hideHalfMark(props.stream.text)))
const step = computed(() => {
  const s = props.stream
  if (s.step) return s.step
  if (text.value.trim()) return ''
  return s.partial ? '正在回答' : '正在想'
})
</script>

<template>
  <div class="row">
    <Speaker :busy="!stream.ended" />
    <Paper>
      <AnswerText v-if="text.trim()" :text="text" :typing="!stream.ended && !step" />
      <div v-if="step" class="step" :class="{ after: text.trim() }" role="status">
        <SvgIcon name="loading" class="spin" :size="16" />{{ step }}
      </div>
    </Paper>
  </div>
</template>

<style lang="scss" scoped>
.row {
  margin-top: 20px;
}

.step {
  display: flex;
  align-items: center;
  gap: 8px;
  color: $ink-2;

  &.after {
    margin-top: 10px;
  }

  .icon {
    color: $primary;
  }
}
</style>
