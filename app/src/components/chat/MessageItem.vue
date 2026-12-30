<script setup>
/**
 * 对话里的一句。四种人四个样子：
 *   顾客自己   靠右，陶土色浅底
 *   小满       便签纸，可能带出处、订单、退款申请单
 *   人工客服   蓝色浅底
 *   系统提示   居中一行小字
 */
import { computed, inject } from 'vue'
import { ask, giveFeedback, live, transfer } from '../../store/chat'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import OrderCard from '../order/OrderCard.vue'
import RefundForm from '../order/RefundForm.vue'
import AnswerText from './AnswerText.vue'
import Paper from './Paper.vue'
import SourceList from './SourceList.vue'
import Speaker from './Speaker.vue'

const props = defineProps({
  m: { type: Object, required: true },
  conv: { type: Object, required: true },
  head: Boolean, // 换人说话了，要写上是谁
  readonly: Boolean, // 这次咨询已经结束，或者在翻以前的，只能看
})

// 聊天页提供的：打开原文、现在开着的是哪条消息的第几个出处
const source = inject('source')

const content = computed(() => props.m.content)
const cites = computed(() => content.value.citations || [])
const citeNow = computed(() => (source.now.value?.messageId === props.m.id ? source.now.value.n : 0))
const openCite = (n) => source.open({ messageId: props.m.id, n, list: cites.value })

const canTransfer = computed(() => !props.readonly && props.conv.status === 'ai')
const isAnswer = computed(() => props.m.sender === 'ai' && props.m.type === 'text')

const askRefund = (o) => ask(`我想退款，订单 ${o.orderNo}（${o.productName} ${o.model}）`)
</script>

<template>
  <div v-if="m.sender === 'system'" class="system said">{{ content.text }}</div>

  <div v-else-if="m.sender === 'customer'" class="row mine">
    <div class="bubble said">{{ content.text }}</div>
  </div>

  <div v-else-if="m.sender === 'agent'" class="row">
    <Speaker v-if="head" agent :name="m.senderName" />
    <div class="bubble agent said">{{ content.text }}</div>
  </div>

  <div v-else class="row">
    <Speaker v-if="head" :name="m.senderName" />
    <Paper v-if="content.text || content.stopped">
      <AnswerText v-if="content.text" :text="content.text" :cites="cites" :now="citeNow" @open="openCite" />
      <p v-if="content.stopped" class="stopped">你让{{ m.senderName || '小满' }}停在了这里</p>
      <SourceList v-if="cites.length" :cites="cites" :now="citeNow" @open="openCite" />
    </Paper>

    <div v-if="m.type === 'orders'" class="cards">
      <OrderCard v-for="o in content.orders" :key="o.id" :order="o">
        <Tap v-if="o.refundable && !readonly" class="btn small" @click="askRefund(o)">我想退款</Tap>
      </OrderCard>
    </div>
    <div v-if="m.type === 'refund'" class="cards">
      <RefundForm :message="m" :readonly="readonly" :ticket-id="conv.ticketId || 0" />
    </div>

    <div v-if="isAnswer && content.offerHuman && canTransfer" class="offer">
      <span>想让真人来处理？前面聊的客服都看得到</span>
      <Tap class="btn small to-human" :disabled="live.busy === 'transfer'" @click="transfer"><SvgIcon name="human" :size="18" />转人工</Tap>
    </div>

    <div v-if="isAnswer && content.text && (!readonly || m.feedback)" class="judge">
      <Tap class="vote" :class="{ yes: m.feedback === 1 }" :disabled="readonly" :aria-pressed="m.feedback === 1" @click="giveFeedback(m, 1)">
        <SvgIcon name="up1" :size="17" />有用
      </Tap>
      <Tap class="vote" :class="{ no: m.feedback === -1 }" :disabled="readonly" :aria-pressed="m.feedback === -1" @click="giveFeedback(m, -1)">
        <SvgIcon name="down1" :size="17" />没用
      </Tap>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.system {
  margin: 18px auto 0;
  max-width: 84%;
  color: $ink-3;
  font-size: 13px;
  text-align: center;
}

.row {
  margin-top: 20px;
}

.mine {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.bubble {
  width: fit-content;
  max-width: min(84%, 520px);
  padding: 9px 14px;
  border-radius: 10px 10px 2px 10px;
  background: $primary-soft;
  font-size: 16px;
  line-height: 1.6;

  &.agent {
    border-radius: 2px 10px 10px 10px;
    background: $agent-soft;
  }
}

.stopped {
  margin-top: 8px;
  color: $ink-3;
  font-size: 13px;
}

.cards {
  display: grid;
  gap: 10px;
  max-width: 460px;
  margin-top: 10px;
}

.offer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 10px;
  padding: 9px 10px 9px 14px;
  border-radius: $radius;
  background: $agent-soft;
  color: #2c4658;
  font-size: 14px;
}

.to-human {
  border-color: $agent;
  background: $agent;
  color: #fff;

  &:hover:not(:disabled) {
    background: #1f4a62;
  }
}

.judge {
  display: flex;
  gap: 4px;
  margin-top: 4px;
}

.vote {
  gap: 5px;
  height: 34px;
  padding: 0 10px 0 8px;
  border-radius: $radius;
  color: $ink-2;
  font-size: 13px;

  &:hover:not(:disabled) {
    background: $hover;
  }

  &.yes {
    background: $ok-soft;
    color: $ok;
    font-weight: 600;
  }

  &.no {
    background: $danger-soft;
    color: $danger;
    font-weight: 600;
  }

  &:disabled {
    cursor: default;
    opacity: 1;
  }
}
</style>
