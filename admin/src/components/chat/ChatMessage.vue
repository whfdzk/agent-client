<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Message } from '@/api/types'
import ToneTag from '@/components/ToneTag.vue'
import { formatMoney, formatTime } from '@/utils/format'
import { REFUND_STATUS_LABEL } from '@/utils/labels'
import CitationList from './CitationList.vue'
import CitedText from './CitedText.vue'
import OrderBrief from './OrderBrief.vue'

// 对话里的一句。顾客在左边，我们这边（AI 和客服）在右边；AI 的一律是青色底，和真人分得开
const props = defineProps<{ message: Message; showHead: boolean; highlight?: boolean }>()

const openedCite = ref<number | null>(null)

const text = computed(() => (props.message.type === 'text' ? props.message.content : null))
const citations = computed(() => text.value?.citations ?? [])

/** 这句 AI 的回答有什么特别的，客服看了心里有数 */
const marks = computed(() => {
  const list: string[] = []
  if (text.value?.cached) list.push('现成答案')
  if (text.value?.degraded) list.push('便宜模型答的')
  if (text.value?.stopped) list.push('顾客打断了')
  if (text.value?.demo) list.push('演示模式')
  return list
})
</script>

<template>
  <p v-if="message.sender === 'system'" class="system">
    <span>{{ message.content.text }}</span>
    <time class="num">{{ formatTime(message.at) }}</time>
  </p>

  <article v-else :class="[message.sender, { highlight, disliked: message.feedback === -1 }]">
    <header v-if="showHead">
      <ToneTag v-if="message.sender === 'ai'" tone="ai" solid>AI</ToneTag>
      <strong>{{ message.senderName }}</strong>
      <time class="num">{{ formatTime(message.at) }}</time>
    </header>

    <div class="body">
      <CitedText :text="message.content.text" :citations="citations" @cite="openedCite = $event" />

      <div v-if="message.type === 'orders'" class="extra">
        <OrderBrief v-for="order in message.content.orders" :key="order.id" :order="order" />
      </div>

      <div v-else-if="message.type === 'refund'" class="extra">
        <OrderBrief :order="message.content.order" />
        <p class="small">
          退款 <b class="num">{{ formatMoney(message.content.order.amount, 2) }}</b>，理由：{{ message.content.reason || '没写' }}
          <br />
          <span class="muted">
            {{
              message.content.refundId === null
                ? 'AI 填好了，顾客还没点提交'
                : `申请单${REFUND_STATUS_LABEL[message.content.status ?? 'pending']}`
            }}
          </span>
        </p>
      </div>

      <CitationList v-if="citations.length" v-model:opened="openedCite" class="cites" :citations="citations" />
    </div>

    <footer v-if="marks.length || message.feedback">
      <span v-for="mark in marks" :key="mark">{{ mark }}</span>
      <ToneTag v-if="message.feedback === -1" tone="high">顾客点了“没用”</ToneTag>
      <ToneTag v-else-if="message.feedback === 1" tone="ok">顾客点了“有用”</ToneTag>
    </footer>
  </article>
</template>

<style scoped lang="scss">
.system {
  display: flex;
  gap: 8px;
  justify-content: center;
  padding: 4px 40px;
  color: var(--ink-3);
  font-size: 12px;
  text-align: center;
}

article {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  max-width: min(82%, 640px);
}

.ai,
.agent {
  align-self: flex-end;
  align-items: flex-end;
}

header {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-bottom: 3px;
  color: var(--ink-3);
  font-size: 12px;

  strong {
    color: var(--ink-2);
    font-weight: 500;
  }
}

.body {
  max-width: 100%;
  padding: 7px 12px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 4px;

  .ai & {
    background: var(--ai-wash);
    border-color: var(--ai-line);
  }

  .agent & {
    background: var(--brand-wash);
    border-color: var(--brand-line);
  }

  // 没用的那句右边加一道红边，往上翻的时候不用细看也能找到
  .disliked & {
    border-right: 3px solid var(--high);
  }

  .highlight & {
    outline: 2px solid var(--high);
    outline-offset: 2px;
  }
}

.extra {
  display: grid;
  gap: 6px;
  min-width: 260px;
  margin-top: 8px;
}

.cites {
  margin-top: 6px;
  padding-top: 5px;
  border-top: 1px solid var(--ai-line);
}

footer {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-top: 3px;
  color: var(--ink-3);
  font-size: 12px;
}
</style>
