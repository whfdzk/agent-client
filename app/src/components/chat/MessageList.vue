<script setup>
/**
 * 消息列表，主要管滚动：
 *   - 人在底部时，来新消息、AI 出字、窗口变矮，都要一直贴着底
 *   - 人往上翻的时候，下面来什么都不能动他正在看的地方
 *   - 往上加载更早的，内容接到上面，眼前那一条不能跳
 * 插槽 top 放在最前面（欢迎语），end 放在最后面（排队、打分）。
 */
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { loadOlder, toBottom } from '../../store/thread'
import { fullTime } from '../../utils/format'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import MessageItem from './MessageItem.vue'
import PendingItem from './PendingItem.vue'
import StreamNote from './StreamNote.vue'

const props = defineProps({
  thread: { type: Object, required: true },
  readonly: Boolean,
})

const TEN_MINUTES = 10 * 60 * 1000

/** 每条要不要带时间、要不要写是谁说的，都要看它前面那条，在这里一次算好 */
const rows = computed(() =>
  props.thread.messages.map((m, i, list) => {
    const prev = list[i - 1]
    const time = !prev || m.at - prev.at > TEN_MINUTES ? fullTime(m.at) : ''
    const head = !!time || prev.sender !== m.sender || prev.senderName !== m.senderName
    return { m, time, head }
  }),
)

// ---------- 滚动 ----------

const box = ref(null)
const inner = ref(null)
const far = ref(false) // 离底部很远，要给一个“回到底部”

let lastTop = 0

// 还没开始问时要从头看欢迎语，不能一上来就滚到底
const started = computed(() => props.readonly || props.thread.pending.length > 0 || props.thread.messages.some((m) => m.sender === 'customer'))

function stickToBottom() {
  const el = box.value
  if (!el || !started.value) return
  el.scrollTop = el.scrollHeight
  lastTop = el.scrollTop
}

function onScroll() {
  const el = box.value
  if (!el?.clientHeight) return // 页面被盖住时高度是 0，算出来的都不对
  const below = el.scrollHeight - el.scrollTop - el.clientHeight
  const wentUp = el.scrollTop < lastTop - 1
  lastTop = el.scrollTop
  // AI 出字时内容一直在变高，滚动事件又总是晚一点到，只看距离会误以为人离开了底部。
  // 所以距离远了还要看是不是往上滚过，才算真的离开
  if (below < 40) atBottom()
  else if (wentUp) props.thread.atBottom = false
  far.value = below > el.clientHeight
  if (el.scrollTop < 200) older()
}

function atBottom() {
  props.thread.atBottom = true
  props.thread.newCount = 0
}

async function older() {
  let oldHeight = 0
  const loaded = await loadOlder(props.thread, () => (oldHeight = box.value?.scrollHeight || 0))
  await nextTick()
  const el = box.value
  if (!loaded || !el) return
  // 上面多出来多高，就往下滚多少，眼前看到的内容一点没动
  el.scrollTop += el.scrollHeight - oldHeight
  lastTop = el.scrollTop
}

watch(
  () => props.thread.scrollId,
  async () => {
    atBottom()
    await nextTick()
    stickToBottom()
  },
)

// 内容变高或者窗口变矮时，原来在底部的继续贴着底
const observer = new ResizeObserver(() => props.thread.atBottom && stickToBottom())
onMounted(() => {
  atBottom() // 从别的页面回来，直接看最新的
  stickToBottom()
  observer.observe(box.value)
  observer.observe(inner.value)
})
onBeforeUnmount(() => observer.disconnect())

const jump = computed(() => {
  if (props.thread.atBottom || !started.value) return ''
  return props.thread.newCount ? `${props.thread.newCount} 条新消息` : far.value ? '回到底部' : ''
})
</script>

<template>
  <div class="wrap">
    <div ref="box" class="box" @scroll="onScroll">
      <div ref="inner" class="column">
        <!-- 高度固定，加载前后不会顶动下面的内容 -->
        <div v-if="thread.hasOlder" class="edge"><SvgIcon name="loading" class="spin" :size="15" />更早的</div>
        <slot v-else name="top" />

        <template v-for="r in rows" :key="r.m.id">
          <div v-if="r.time" class="time num">{{ r.time }}</div>
          <MessageItem :m="r.m" :conv="thread.conv" :head="r.head" :readonly="readonly" />
        </template>
        <PendingItem v-for="p in thread.pending" :key="p.key" :item="p" />
        <StreamNote v-if="thread.stream" :stream="thread.stream" />
        <slot name="end" />
      </div>
    </div>

    <Tap v-if="jump" class="jump" @click="toBottom(thread)"><SvgIcon name="down" :size="16" />{{ jump }}</Tap>
  </div>
</template>

<style lang="scss" scoped>
.wrap {
  position: relative;
  flex: 1;
  min-height: 0;
}

.box {
  height: 100%;
  overflow-y: auto;
  // 浏览器也会自己调整滚动位置，和上面 older() 里做的重复了，会跳两次，所以关掉
  overflow-anchor: none;
  overscroll-behavior: contain;
}

.column {
  box-sizing: border-box;
  max-width: calc(#{$column} + 48px);
  margin: 0 auto;
  padding: 0 14px 22px;

  @media (min-width: $wide) {
    padding: 0 24px 28px;
  }
}

.edge {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 44px;
  color: $ink-2;
  font-size: 13px;
}

.time {
  margin-top: 24px;
  color: $ink-3;
  font-size: 13px;
  text-align: center;
}

.jump {
  position: absolute;
  bottom: 12px;
  left: 50%;
  gap: 4px;
  height: 36px;
  padding: 0 16px 0 12px;
  border: 1px solid $primary;
  border-radius: $radius;
  background: $paper;
  color: $primary-dark;
  font-size: 14px;
  transform: translateX(-50%);

  &:hover {
    background: $primary-faint;
  }
}
</style>
