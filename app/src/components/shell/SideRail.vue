<script setup>
/** 宽屏左边一条：导航、以前的咨询、我 */
import { onMounted } from 'vue'
import { live, startNew } from '../../store/chat'
import { config } from '../../store/config'
import { history, loadHistory, pastConvs } from '../../store/history'
import { session } from '../../store/session'
import { tickets } from '../../store/tickets'
import { goChat, goTab, openConv } from '../../utils/nav'
import Avatar from '../base/Avatar.vue'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import Logo from '../brand/Logo.vue'
import ConvRow from './ConvRow.vue'

defineProps({
  tab: { type: String, required: true },
  convId: { type: Number, default: 0 },
})

const LINKS = [
  { name: 'chat', text: '咨询', icon: 'chat' },
  { name: 'tickets', text: '我的工单', icon: 'ticket' },
  { name: 'orders', text: '我的订单', icon: 'order' },
]

onMounted(() => {
  if (!history.loaded) loadHistory()
})

async function fresh() {
  if (await startNew()) goChat()
}

// 正在进行的这次点“咨询”就能看到，不放进“以前的”里
const open = (c) => (c.id === live.conv?.id ? goChat() : openConv(c.id))
</script>

<template>
  <div class="rail">
    <Tap class="brand" aria-label="迅答，回到咨询" @click="goChat">
      <Logo :size="34" />
      <span class="names"><b>迅答</b><i>{{ config.shopName }}</i></span>
    </Tap>

    <Tap class="btn fresh" :disabled="live.busy === 'new'" @click="fresh"><SvgIcon name="plus" :size="18" />开始新的咨询</Tap>

    <div class="links">
      <Tap v-for="l in LINKS" :key="l.name" class="to" :class="{ on: l.name === tab && !convId }" @click="goTab(l.name)">
        <SvgIcon :name="l.icon" :size="20" />{{ l.text }}
        <i v-if="l.name === 'chat' && live.unseen" class="count num">{{ live.unseen }}</i>
        <i v-if="l.name === 'tickets' && tickets.news" class="dot" aria-label="有新进展" />
      </Tap>
    </div>

    <div class="label">以前的咨询</div>
    <div class="past">
      <template v-for="c in pastConvs" :key="c.id">
        <ConvRow v-if="c.id !== live.conv?.id" :conv="c" compact :on="c.id === convId" @click="open(c)" />
      </template>
      <p v-if="history.error" class="hint">没取到。<Tap class="link" @click="loadHistory">再试一次</Tap></p>
      <p v-else-if="history.loaded && !pastConvs.length" class="hint">聊过的会留在这里，随时能翻回来看</p>
    </div>

    <Tap class="me" :class="{ on: tab === 'me' }" @click="goTab('me')">
      <Avatar :name="session.user?.nickname" :size="32" />
      <span class="ellipsis nick">{{ session.user?.nickname }}</span>
      <SvgIcon name="right" :size="16" />
    </Tap>
  </div>
</template>

<style lang="scss" scoped>
.rail {
  flex: none;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  width: $rail;
  height: 100%;
  padding: 18px 12px 10px;
  border-right: 1px solid $line;
  background: $side;
}

.brand {
  justify-content: flex-start;
  gap: 10px;
  margin: 0 6px 18px;
}

.names {
  display: flex;
  flex-direction: column;
  line-height: 1.25;

  b {
    font-size: 19px;
    letter-spacing: 3px;
  }

  i {
    color: $ink-2;
    font-size: 12px;
    font-style: normal;
  }
}

.fresh {
  color: $primary-dark;
}

.links {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin: 14px 0 0;
}

.to {
  justify-content: flex-start;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  border-radius: $radius;
  color: $ink-2;

  &:hover {
    background: #eadfce;
    color: $ink;
  }

  &.on {
    background: #e8d8c2;
    color: $ink;
    font-weight: 600;

    .icon {
      color: $primary;
    }
  }
}

.count {
  min-width: 20px;
  margin-left: auto;
  border-radius: 10px;
  background: $primary;
  color: #fff;
  font-size: 12px;
  font-style: normal;
  line-height: 20px;
  text-align: center;
}

.dot {
  width: 8px;
  height: 8px;
  margin-left: auto;
  border-radius: 50%;
  background: $primary;
}

.label {
  margin: 22px 12px 6px;
  color: $ink-2;
  font-size: 13px;
}

.past {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.hint {
  padding: 4px 12px;
  color: $ink-2;
  font-size: 13px;
}

.me {
  gap: 10px;
  height: 50px;
  margin-top: 8px;
  padding: 0 10px;
  border-radius: $radius;
  color: $ink-2;

  &:hover,
  &.on {
    background: #eadfce;
  }
}

.nick {
  flex: 1;
  color: $ink;
}
</style>
