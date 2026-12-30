<script setup>
/** 窄屏底部的三个标签 */
import { live } from '../../store/chat'
import { tickets } from '../../store/tickets'
import { goTab } from '../../utils/nav'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'

defineProps({ tab: { type: String, required: true } })

const TABS = [
  { name: 'chat', text: '咨询', icon: 'chat' },
  { name: 'tickets', text: '工单', icon: 'ticket' },
  { name: 'me', text: '我的', icon: 'user' },
]
</script>

<template>
  <div class="bar">
    <Tap v-for="t in TABS" :key="t.name" class="tab" :class="{ on: t.name === tab }" @click="t.name !== tab && goTab(t.name)">
      <span class="pic">
        <SvgIcon :name="t.icon" :size="23" />
        <i v-if="t.name === 'chat' && live.unseen" class="count num">{{ live.unseen }}</i>
        <i v-if="t.name === 'tickets' && tickets.news" class="dot" aria-label="有新进展" />
      </span>
      {{ t.text }}
    </Tap>
  </div>
</template>

<style lang="scss" scoped>
.bar {
  flex: none;
  display: flex;
  height: $tab-h;
  padding-bottom: env(safe-area-inset-bottom);
  border-top: 1px solid $line;
  background: $side;
}

.tab {
  flex: 1;
  flex-direction: column;
  gap: 1px;
  color: $ink-2;
  font-size: 12px;
  line-height: 16px;

  &.on {
    color: $primary-dark;
    font-weight: 600;
  }
}

.pic {
  position: relative;
}

.count,
.dot {
  position: absolute;
  top: -4px;
  left: 16px;
  background: $primary;
}

.count {
  min-width: 18px;
  border-radius: 9px;
  color: #fff;
  font-size: 11px;
  font-style: normal;
  line-height: 18px;
  text-align: center;
}

.dot {
  top: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
</style>
