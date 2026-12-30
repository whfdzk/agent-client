<script setup>
/** 我的工单 */
import { watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import StateTip from '../../components/base/StateTip.vue'
import SvgIcon from '../../components/base/SvgIcon.vue'
import PageFrame from '../../components/shell/PageFrame.vue'
import TicketCard from '../../components/ticket/TicketCard.vue'
import { session } from '../../store/session'
import { loadTickets, tickets } from '../../store/tickets'
import { goChat, goLogin, openTicket } from '../../utils/nav'
import { usePageActive } from '../../utils/page'

onLoad(() => session.token || goLogin())
let active = false
usePageActive(
  () => {
    active = true
    tickets.news = false
    loadTickets()
  },
  () => (active = false),
)
// 正看着列表时来的进展，不用再点红点
watch(
  () => tickets.changed,
  () => active && (tickets.news = false),
)
</script>

<template>
  <PageFrame v-if="session.token" title="我的工单" tab="tickets">
    <div v-if="tickets.list.length" class="list">
      <p class="intro">转给客服的事都在这里，处理到哪一步随时能看。</p>
      <TicketCard v-for="t in tickets.list" :key="t.id" :ticket="t" @click="openTicket(t.id)" />
    </div>
    <StateTip v-else-if="tickets.error" :text="tickets.error" action="再试一次" @action="loadTickets" />
    <StateTip v-else-if="!tickets.loaded" loading text="正在取工单" />
    <StateTip v-else text="还没有工单。转人工、申请退款以后，会在这里看到进度" action="去咨询" @action="goChat">
      <SvgIcon name="ticket" :size="44" class="empty" />
    </StateTip>
  </PageFrame>
</template>

<style lang="scss" scoped>
.list {
  display: grid;
  gap: 12px;
}

.intro {
  color: $ink-2;
}

.empty {
  color: #c39a76;
}
</style>
