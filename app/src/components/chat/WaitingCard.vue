<script setup>
/** 排队等客服。最怕的是换个人又要从头说一遍，所以先把这件事讲清楚 */
import { openTicket } from '../../utils/nav'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'

defineProps({ conv: { type: Object, required: true } })
</script>

<template>
  <div class="waiting" role="status">
    <div class="top">
      <span class="seat"><SvgIcon name="human" :size="22" /></span>
      <div>
        <b>正在排队，有客服空下来就会接</b>
        <p>前面聊的客服都看得到，不用再说一遍。想补充什么，现在就可以接着打字。</p>
      </div>
    </div>
    <div class="foot">
      <span>可以先去忙别的，客服回了会在“咨询”上提醒你</span>
      <Tap v-if="conv.ticketId" class="more" @click="openTicket(conv.ticketId)">看工单进度<SvgIcon name="right" :size="15" /></Tap>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.waiting {
  margin-top: 20px;
  padding: 14px 16px 10px;
  border: 1px solid #b9d0dd;
  border-radius: $radius;
  background: $agent-soft;
}

.top {
  display: flex;
  gap: 12px;

  b {
    color: $agent;
    font-size: 16px;
  }

  p {
    margin-top: 2px;
  }
}

.seat {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border: 2px dashed $agent;
  border-radius: 50%;
  color: $agent;
  animation: breathe 2.4s ease-in-out infinite;
}

@keyframes breathe {
  50% {
    opacity: 0.45;
  }
}

.foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 2px 12px;
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid #c5d8e3;
  color: #43596a;
  font-size: 13px;
}

.more {
  min-height: 30px;
  color: $agent;
  font-weight: 600;
}
</style>
