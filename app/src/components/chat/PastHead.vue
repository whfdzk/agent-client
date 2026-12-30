<script setup>
/** 翻以前的咨询时，聊天页最上面的一条 */
import { goBack, goChat } from '../../utils/nav'
import { fullTime } from '../../utils/format'
import { wide } from '../../utils/layout'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'

defineProps({ conv: { type: Object, default: null } })
</script>

<template>
  <div class="head">
    <div class="inner">
      <Tap v-if="!wide" class="icon-btn" aria-label="返回" @click="goBack('chat')"><SvgIcon name="back" :size="24" /></Tap>
      <div class="names">
        <div class="name ellipsis">{{ conv?.title || '以前的咨询' }}</div>
        <div class="sub num">{{ conv?.createdAt ? `${fullTime(conv.createdAt)} 的咨询，只能看` : '只能看' }}</div>
      </div>
      <Tap class="btn small" @click="goChat">回到现在的</Tap>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.head {
  flex: none;
  border-bottom: 1px solid $line;
  background: $side;
}

.inner {
  display: flex;
  align-items: center;
  gap: 8px;
  box-sizing: border-box;
  max-width: calc(#{$column} + 48px);
  height: 60px;
  margin: 0 auto;
  padding: 0 14px 0 6px;

  @media (min-width: $wide) {
    padding: 0 24px;
  }
}

.names {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 16px;
  font-weight: 700;
  line-height: 1.4;
}

.sub {
  color: $ink-2;
  font-size: 13px;
  line-height: 1.4;
}
</style>
