<script setup>
/** 以前的咨询（窄屏用。宽屏时左边一条里就有） */
import { computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import StateTip from '../../components/base/StateTip.vue'
import SvgIcon from '../../components/base/SvgIcon.vue'
import ConvRow from '../../components/shell/ConvRow.vue'
import PageFrame from '../../components/shell/PageFrame.vue'
import { live } from '../../store/chat'
import { history, loadHistory, pastConvs } from '../../store/history'
import { session } from '../../store/session'
import { goChat, goLogin, openConv } from '../../utils/nav'
import { usePageActive } from '../../utils/page'

onLoad(() => session.token || goLogin())
usePageActive(loadHistory)

const list = computed(() => pastConvs.value.filter((c) => c.id !== live.conv?.id))
</script>

<template>
  <PageFrame v-if="session.token" title="以前的咨询" tab="me" back="me">
    <div v-if="list.length" class="card list">
      <ConvRow v-for="c in list" :key="c.id" :conv="c" @click="openConv(c.id)" />
    </div>
    <StateTip v-else-if="history.error" :text="history.error" action="再试一次" @action="loadHistory" />
    <StateTip v-else-if="!history.loaded" loading text="正在取以前的咨询" />
    <StateTip v-else text="聊过的会留在这里，随时能翻回来看" action="去咨询" @action="goChat">
      <SvgIcon name="history" :size="44" class="empty" />
    </StateTip>
  </PageFrame>
</template>

<style lang="scss" scoped>
.list {
  overflow: hidden;

  > :last-child {
    border-bottom: 0;
  }
}

.empty {
  color: #c39a76;
}
</style>
