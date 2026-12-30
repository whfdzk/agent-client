<script setup>
/** 我发的、服务器还没确认的一句 */
import { deliver, forget } from '../../store/chat'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'

defineProps({ item: { type: Object, required: true } })
</script>

<template>
  <div class="row">
    <div class="bubble said" :class="{ failed: item.state === 'failed' }">{{ item.text }}</div>
    <div v-if="item.state === 'sending'" class="state"><SvgIcon name="loading" class="spin" :size="13" />正在发送</div>
    <div v-else class="state bad" role="alert">
      <span>没发出去：{{ item.error }}</span>
      <Tap class="act" @click="deliver(item)">重新发</Tap>
      <Tap class="act" @click="forget(item)">不发了</Tap>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.row {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  margin-top: 14px;
}

.bubble {
  max-width: min(84%, 520px);
  padding: 9px 14px;
  border-radius: 10px 10px 2px 10px;
  background: $primary-soft;
  font-size: 16px;
  line-height: 1.6;

  &.failed {
    background: $danger-soft;
  }
}

.state {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 4px 10px;
  margin-top: 4px;
  color: $ink-3;
  font-size: 13px;

  &.bad {
    color: $danger;
  }
}

.act {
  min-height: 32px;
  color: $primary-dark;
  font-weight: 600;
  text-decoration: underline;
  text-underline-offset: 3px;
}
</style>
