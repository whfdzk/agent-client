<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import type { Message } from '@/api/types'
import ChatMessage from './ChatMessage.vue'

// 整段对话。打开时停在最下面；传了 focusId 就停在那一句（从“没用的回答”点进来时用）
const props = defineProps<{ messages: Message[]; focusId?: number }>()

const box = ref<HTMLDivElement>()
const atBottom = ref(true)
const missed = ref(false)

/** 同一个人两分钟内接着说的，名字和时间只写一次，省地方 */
const rows = computed(() =>
  props.messages.map((message, i) => {
    const previous = props.messages[i - 1]
    const follow = previous?.sender === message.sender && message.at - previous.at < 120_000
    return { message, showHead: !follow }
  }),
)

function toBottom() {
  missed.value = false
  if (box.value) box.value.scrollTop = box.value.scrollHeight
}

function onScroll() {
  const el = box.value
  if (!el) return
  // 差几十像素也算在最下面，不然字体缩放时会差一点点永远到不了底
  atBottom.value = el.scrollHeight - el.scrollTop - el.clientHeight < 60
  if (atBottom.value) missed.value = false
}

onMounted(() => {
  const target = props.focusId ? box.value?.querySelector(`[data-id="${props.focusId}"]`) : null
  if (target) target.scrollIntoView({ block: 'center' })
  else toBottom()
})

// 来了新消息：本来就在最下面就跟着往下走；正在往上翻旧的，就别把人拽下来，只提示一声
watch(
  () => props.messages.at(-1)?.id,
  async () => {
    const follow = atBottom.value || props.messages.at(-1)?.sender === 'agent'
    await nextTick()
    if (follow) toBottom()
    else missed.value = true
  },
)
</script>

<template>
  <div class="wrap">
    <div ref="box" class="thread" tabindex="0" aria-label="对话内容" @scroll.passive="onScroll">
      <ChatMessage
        v-for="{ message, showHead } in rows"
        :key="message.id"
        :data-id="message.id"
        :message="message"
        :show-head="showHead"
        :highlight="message.id === focusId"
        :class="{ gap: showHead }"
      />
      <p v-if="!messages.length" class="none">还没有说过话</p>
    </div>
    <button v-if="missed" type="button" class="more" @click="toBottom">下面有新消息</button>
  </div>
</template>

<style scoped lang="scss">
.wrap {
  position: relative;
  min-height: 0;
}

.thread {
  display: flex;
  flex-direction: column;
  gap: 5px;
  height: 100%;
  padding: 14px 20px 20px;
  overflow-y: auto;

  &:focus-visible {
    outline-offset: -2px;
  }
}

.gap:not(:first-child) {
  margin-top: 9px;
}

.none {
  margin: auto;
  color: var(--ink-3);
}

.more {
  position: absolute;
  bottom: 12px;
  left: 50%;
  padding: 4px 14px;
  color: #fff;
  font-size: 13px;
  background: var(--brand);
  border: 0;
  border-radius: 4px;
  transform: translateX(-50%);
  cursor: pointer;
}
</style>
