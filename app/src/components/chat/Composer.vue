<script setup>
/** 输入区。从“我的订单”过来时，上面夹着那张订单 */
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { live, sendText, startNew, stopStream } from '../../store/chat'
import { wide } from '../../utils/layout'
import NativeTextarea from '../base/NativeTextarea'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import ProductPic from '../brand/ProductPic.vue'

const MAX = 500 // 后端规定一句最多 500 字

const status = computed(() => live.conv?.status)
const hint = computed(
  () =>
    ({
      waiting: '想补充什么，先写在这里',
      human: `跟${live.conv?.agentName || '客服'}说`,
    })[status.value] || (live.order ? '想问这个订单什么' : '有什么要问的'),
)

// ---------- 带着订单问 ----------

const ORDER_ASKS = ['现在到哪了', '我想退款', '不会用', '好像坏了']

// 接口只收文字，所以把订单号写进话里，AI 和客服都看得到
const prefix = computed(() => {
  const o = live.order
  return o ? `关于订单 ${o.orderNo}（${o.productName} ${o.model}）：` : ''
})
const left = computed(() => MAX - prefix.value.length)

// ---------- 输入和发送 ----------

const input = ref(null)

/** 写几行就长到几行高，最多到 132，再多就在框里滚 */
function fitHeight() {
  const el = input.value?.el
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${Math.min(el.scrollHeight, 132)}px`
}
watch(
  () => live.draft,
  () => nextTick(fitHeight),
)
onMounted(() => {
  fitHeight()
  if (wide.value) input.value?.el.focus() // 手机上不自动弹键盘，会挡住内容
})

const ready = computed(() => !!live.draft.trim() && !live.stream)

function send(text) {
  if (live.stream) return
  sendText(prefix.value + text)
  live.order = null
}

function sendDraft() {
  if (!ready.value) return
  send(live.draft.trim())
  live.draft = ''
}

function onKeydown(e) {
  // 正在用输入法选字，这时的回车是给输入法的
  if (e.isComposing || e.keyCode === 229) return
  if (e.key !== 'Enter' || e.shiftKey) return
  e.preventDefault()
  sendDraft()
}
</script>

<template>
  <div class="composer">
    <div v-if="status === 'closed'" class="column ended">
      <span>这次咨询结束了，还有事就再开一次</span>
      <Tap class="btn primary" :disabled="!!live.busy" @click="startNew">开始新的咨询</Tap>
    </div>

    <div v-else class="column">
      <div v-if="live.order" class="order">
        <div class="which">
          <ProductPic :name="live.order.productName" :size="36" />
          <div class="ellipsis">问这个订单：<b>{{ live.order.productName }} {{ live.order.model }}</b></div>
          <Tap class="icon-btn" aria-label="不问这个订单了" @click="live.order = null"><SvgIcon name="close" :size="18" /></Tap>
        </div>
        <div class="asks">
          <Tap v-for="q in ORDER_ASKS" :key="q" class="btn small" :disabled="!!live.stream" @click="send(q)">{{ q }}</Tap>
        </div>
      </div>

      <div class="line">
        <NativeTextarea
          ref="input"
          v-model="live.draft"
          class="box"
          rows="1"
          :maxlength="left"
          :placeholder="hint"
          enterkeyhint="send"
          aria-label="输入要问的话"
          @keydown="onKeydown"
        />
        <!-- mousedown.prevent：点发送时输入框不失去焦点，手机键盘就不会收起来又弹出来 -->
        <Tap v-if="live.stream" class="go stop" :disabled="live.stream.stopping" @click="stopStream"><SvgIcon name="stop" :size="18" />停下</Tap>
        <Tap v-else class="go" aria-label="发送" :disabled="!ready" @mousedown.prevent @click="sendDraft"><SvgIcon name="send" :size="22" /></Tap>
      </div>
      <div v-if="live.draft.length > left - 60" class="count num">还能写 {{ left - live.draft.length }} 个字</div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.composer {
  flex: none;
  border-top: 1px solid $line;
  background: $side;

  @media (min-width: $wide) {
    border: 0;
    background: none;
  }
}

.column {
  box-sizing: border-box;
  max-width: calc(#{$column} + 48px);
  margin: 0 auto;
  padding: 9px 12px;

  @media (min-width: $wide) {
    padding: 4px 24px 22px;
  }
}

.ended {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px 16px;
  padding-top: 12px;
  color: $ink-2;
}

.line {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 5px;
  border: 1px solid #cdb79c;
  border-radius: 8px;
  background: #fff;

  &:focus-within {
    border-color: $primary;
  }
}

.box {
  flex: 1;
  display: block;
  box-sizing: border-box;
  min-width: 0;
  min-height: 38px;
  padding: 7px 9px;
  border: 0;
  outline: 0;
  background: none;
  color: $ink;
  font: inherit;
  font-size: 16px; // 小于 16px 时，iPhone 点进来会把整个页面放大
  line-height: 24px;
  resize: none;

  &::placeholder {
    color: #857161;
  }
}

.go {
  flex: none;
  gap: 5px;
  min-width: 42px;
  height: 38px;
  border-radius: 5px;
  background: $primary;
  color: #fff;

  &:hover:not(:disabled) {
    background: $primary-dark;
  }

  &:disabled {
    background: #dccbb6;
    color: #6f5b4c;
    opacity: 1;
  }
}

.stop {
  padding: 0 14px 0 10px;
  background: $ink;

  &:hover:not(:disabled) {
    background: #4a372d;
  }
}

.count {
  margin-top: 4px;
  color: $ink-2;
  font-size: 12px;
  text-align: right;
}

.order {
  margin-bottom: 8px;
  padding: 8px;
  border: 1px solid #dccbb4;
  border-radius: $radius;
  background: $paper;
}

.which {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;

  .ellipsis {
    flex: 1;
  }
}

.asks {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}
</style>
