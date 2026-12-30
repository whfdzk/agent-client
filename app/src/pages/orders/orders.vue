<script setup>
/** 我的订单。每一张都能带着去问客服 */
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { api } from '../../api'
import StateTip from '../../components/base/StateTip.vue'
import SvgIcon from '../../components/base/SvgIcon.vue'
import Tap from '../../components/base/Tap'
import OrderCard from '../../components/order/OrderCard.vue'
import PageFrame from '../../components/shell/PageFrame.vue'
import { askAbout } from '../../store/chat'
import { session } from '../../store/session'
import { goChat, goLogin } from '../../utils/nav'
import { usePageActive } from '../../utils/page'

const orders = ref(null) // null 是还没取到
const error = ref('')

onLoad(() => session.token || goLogin())
usePageActive(load) // 每次回到这一页都重新取，物流会变

async function load() {
  error.value = ''
  try {
    orders.value = await api.orders()
  } catch (e) {
    error.value = e.message
  }
}

async function ask(order) {
  if (await askAbout(order)) goChat()
}
</script>

<template>
  <PageFrame v-if="session.token" title="我的订单" tab="orders" back="me">
    <div v-if="orders?.length" class="list">
      <OrderCard v-for="o in orders" :key="o.id" :order="o">
        <Tap class="btn small" @click="ask(o)"><SvgIcon name="chat" :size="17" />问问客服</Tap>
      </OrderCard>
    </div>
    <StateTip v-else-if="error" :text="error" action="再试一次" @action="load" />
    <StateTip v-else-if="!orders" loading text="正在取订单" />
    <StateTip v-else text="这个账号下还没有订单" action="去咨询" @action="goChat">
      <SvgIcon name="order" :size="44" class="empty" />
    </StateTip>
  </PageFrame>
</template>

<style lang="scss" scoped>
.list {
  display: grid;
  gap: 12px;
}

.empty {
  color: #c39a76;
}
</style>
