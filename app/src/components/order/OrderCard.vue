<script setup>
/** 一张订单：商品、状态、走到哪一步、物流进展。聊天里和“我的订单”都用它，按钮由用它的地方放进插槽 */
import { computed } from 'vue'
import { fullTime, money } from '../../utils/format'
import SvgIcon from '../base/SvgIcon.vue'
import ProductPic from '../brand/ProductPic.vue'

const props = defineProps({ order: { type: Object, required: true } })

const TONE = { paid: 'warn', shipped: 'primary', signed: 'ok', refunding: 'warn', refunded: '' }

const steps = computed(() => {
  const o = props.order
  return [
    { text: '付款', at: o.paidAt },
    { text: '发货', at: o.shippedAt },
    { text: '签收', at: o.signedAt },
  ]
})
</script>

<template>
  <div class="card order">
    <div class="top">
      <ProductPic :name="order.productName" :size="60" />
      <div class="what">
        <div class="name">{{ order.productName }} {{ order.model }}</div>
        <div class="no num">订单 {{ order.orderNo }}</div>
        <div class="num">{{ money(order.amount) }}</div>
      </div>
      <span class="tag" :class="TONE[order.status]">{{ order.statusText }}</span>
    </div>

    <div class="steps">
      <div v-for="s in steps" :key="s.text" class="step" :class="{ done: s.at }">
        <i class="bead" />
        <span>{{ s.text }}</span>
        <span class="when num">{{ s.at ? fullTime(s.at) : '还没到' }}</span>
      </div>
    </div>

    <div v-if="order.expressStep || order.expressNo" class="express">
      <SvgIcon name="truck" :size="18" />
      <div>
        <div v-if="order.expressStep">{{ order.expressStep }}</div>
        <div v-if="order.expressNo" class="no num said">{{ order.expressCompany }} {{ order.expressNo }}</div>
      </div>
    </div>

    <div v-if="$slots.default" class="foot"><slot /></div>
  </div>
</template>

<style lang="scss" scoped>
.order {
  padding: 14px;
  font-size: 14px;
}

.top {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.what {
  flex: 1;
  min-width: 0;
  line-height: 1.5;
}

.name {
  font-size: 16px;
  font-weight: 600;
}

.no {
  color: $ink-3;
  font-size: 13px;
}

/* 三个珠子一条线，走到哪一步，线就实到哪一步 */
.steps {
  display: flex;
  margin-top: 14px;
}

.step {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  padding-top: 16px;
  color: $ink-3;
  font-size: 13px;
  line-height: 18px;

  &:not(:first-child)::before {
    content: '';
    position: absolute;
    top: 5px;
    right: 100%;
    width: calc(100% - 10px);
    height: 2px;
    margin-right: 0;
    background: $line;
  }

  &.done {
    color: $ink;

    &::before {
      background: $primary;
    }

    .bead {
      border-color: $primary;
      background: $primary;
    }
  }
}

.bead {
  position: absolute;
  top: 1px;
  left: 0;
  box-sizing: border-box;
  width: 10px;
  height: 10px;
  border: 2px solid #cdbba3;
  border-radius: 50%;
}

.when {
  color: $ink-3;
  font-size: 12px;
}

.express {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  padding: 9px 10px;
  border-radius: 4px;
  background: $side;
  line-height: 1.5;

  .icon {
    margin-top: 2px;
    color: $primary;
  }

  .no {
    color: $ink-2;
  }
}

.foot {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 12px;
}
</style>
