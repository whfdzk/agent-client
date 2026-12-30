<script setup>
/** 结束后打分 */
import { ref } from 'vue'
import { rate } from '../../store/chat'
import Stars from '../base/Stars.vue'

const props = defineProps({ conv: { type: Object, required: true } })

const WORDS = ['', '很不满意', '不太满意', '还可以', '满意', '很满意']
const busy = ref(false)

async function pick(n) {
  if (busy.value) return
  busy.value = true
  await rate(props.conv, n)
  busy.value = false
}
</script>

<template>
  <div class="rate">
    <template v-if="conv.rating">
      <Stars :value="conv.rating" :size="22" />
      <span>你打了 {{ conv.rating }} 分，{{ WORDS[conv.rating] }}。谢谢</span>
    </template>
    <template v-else>
      <b>这次帮上忙了吗？</b>
      <Stars editable :size="32" @pick="pick" />
      <span>点星星打分，1 颗是{{ WORDS[1] }}，5 颗是{{ WORDS[5] }}</span>
    </template>
  </div>
</template>

<style lang="scss" scoped>
.rate {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  margin-top: 24px;
  padding: 18px 16px;
  border-top: 1px solid $line;
  border-bottom: 1px solid $line;
  text-align: center;

  span {
    color: $ink-2;
    font-size: 13px;
  }
}
</style>
