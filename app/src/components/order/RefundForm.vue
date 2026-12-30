<script setup>
/**
 * 退款申请单。AI 只负责填好，钱的事一定由人来点：
 * 顾客点“提交申请”才会交给客服，客服同意了才退钱。
 */
import { computed, ref } from 'vue'
import { submitRefund } from '../../store/chat'
import { toast } from '../../utils/feedback'
import { money } from '../../utils/format'
import { openTicket } from '../../utils/nav'
import NativeTextarea from '../base/NativeTextarea'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import ProductPic from '../brand/ProductPic.vue'

const props = defineProps({
  message: { type: Object, required: true },
  readonly: Boolean, // 在翻以前的咨询
  ticketId: { type: Number, default: 0 },
})

const form = computed(() => props.message.content)
const sent = computed(() => !!form.value.refundId)

const reason = ref(form.value.reason || '')
const busy = ref(false)

async function submit() {
  if (!reason.value.trim()) return toast('写一下为什么要退，客服好处理')
  busy.value = true
  await submitRefund(props.message, reason.value.trim())
  busy.value = false
}

/** 三步：提交了、客服看过了、结果。now 是正停在哪一步 */
const progress = computed(() => {
  const { status } = form.value
  const last = { approved: '同意退款', rejected: '没有同意' }[status] || '退款'
  return [
    { text: '已提交', done: true },
    { text: status === 'pending' ? '客服在看' : '客服看过了', done: status !== 'pending', now: status === 'pending' },
    { text: last, done: status === 'approved', bad: status === 'rejected' },
  ]
})

const RESULT = {
  pending: '客服同意以后才会退钱。有进展会在这里告诉你。',
  approved: '客服同意了，钱会原路退回你付款的账户。',
  rejected: '客服没有同意。原因写在工单里，也可以直接在这里问。',
}
</script>

<template>
  <div class="card refund">
    <div class="title"><b>退款申请单</b><span v-if="!sent" class="tag warn">还没提交</span></div>

    <div class="goods">
      <ProductPic :name="form.order.productName" :size="46" />
      <div class="what">
        <div class="name">{{ form.order.productName }} {{ form.order.model }}</div>
        <div class="no num">订单 {{ form.order.orderNo }}</div>
      </div>
      <div class="money"><span>退款</span><b class="num">{{ money(form.order.amount) }}</b></div>
    </div>

    <template v-if="!sent">
      <div class="label">退款原因<span v-if="!readonly">（小满帮你写的，可以改）</span></div>
      <p v-if="readonly" class="reason said">{{ form.reason }}</p>
      <NativeTextarea v-else v-model="reason" class="box" rows="3" maxlength="200" aria-label="退款原因" />
      <template v-if="!readonly">
        <p class="note">点“提交申请”以后才会交给客服，客服同意后才退钱。</p>
        <Tap class="btn primary block" :disabled="busy" @click="submit">{{ busy ? '正在提交' : '提交申请' }}</Tap>
      </template>
      <p v-else class="note">这张申请单当时没有提交。</p>
    </template>

    <template v-else>
      <div class="label">退款原因</div>
      <p class="reason said">{{ form.reason }}</p>
      <div class="steps">
        <div v-for="s in progress" :key="s.text" class="step" :class="{ done: s.done, now: s.now, bad: s.bad }">
          <i class="bead"><SvgIcon v-if="s.done || s.bad" :name="s.bad ? 'close' : 'check'" :size="12" /></i>{{ s.text }}
        </div>
      </div>
      <p class="note">{{ RESULT[form.status] }}</p>
      <Tap v-if="ticketId" class="link more" @click="openTicket(ticketId)">看处理进度<SvgIcon name="right" :size="15" /></Tap>
    </template>
  </div>
</template>

<style lang="scss" scoped>
.refund {
  padding: 14px;
  border-top: 3px solid $primary;
  font-size: 14px;
}

.title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
}

.goods {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
  padding-bottom: 12px;
  border-bottom: 1px dashed #d6c5ae;
}

.what {
  flex: 1;
  min-width: 0;
  line-height: 1.45;
}

.name {
  font-weight: 600;
}

.no {
  overflow-wrap: anywhere;
  color: $ink-3;
  font-size: 12px;
}

.money {
  text-align: right;
  line-height: 1.4;

  span {
    display: block;
    color: $ink-3;
    font-size: 12px;
  }

  b {
    color: $primary-dark;
    font-size: 18px;
  }
}

.label {
  margin: 12px 0 5px;
  color: $ink-2;
  font-size: 13px;
}

.box {
  display: block;
  box-sizing: border-box;
  width: 100%;
  padding: 9px 11px;
  border: 1px solid #cdbba3;
  border-radius: $radius;
  outline: 0;
  background: #fff;
  color: $ink;
  font: inherit;
  font-size: 16px; // 小于 16px 时，iPhone 点进来会把整个页面放大
  line-height: 1.5;
  resize: none;

  &:focus {
    border-color: $primary;
  }
}

.note {
  margin: 10px 0;
  color: $ink-2;
  font-size: 13px;
}

.steps {
  display: flex;
  gap: 6px;
  margin-top: 14px;
}

.step {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 6px;
  color: $ink-3;
  font-size: 13px;
  white-space: nowrap;

  &.done,
  &.now {
    color: $ink;
  }

  &.now .bead {
    border-color: $primary;
    background: $primary-soft;
  }

  &.done .bead {
    border-color: $ok;
    background: $ok;
  }

  &.bad {
    color: $danger;

    .bead {
      border-color: $danger;
      background: $danger;
    }
  }
}

.bead {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  width: 18px;
  height: 18px;
  border: 2px solid #cdbba3;
  border-radius: 50%;
  color: #fff;
}

.more {
  font-size: 14px;
}
</style>
