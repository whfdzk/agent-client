<script setup>
/** 聊天页最上面一条：现在是谁在跟你说话。换成真人时整条变成蓝色 */
import { computed } from 'vue'
import { live, startNew, transfer } from '../../store/chat'
import { config } from '../../store/config'
import { confirm } from '../../utils/feedback'
import { wide } from '../../utils/layout'
import Avatar from '../base/Avatar.vue'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import XiaoMan from '../brand/XiaoMan.vue'

const conv = computed(() => live.conv)
const status = computed(() => conv.value?.status || 'ai')

const words = computed(
  () =>
    ({
      ai: [config.botName, 'AI 客服，随时可以换成真人'],
      waiting: ['正在给你转人工', '排队中，可以先补充情况'],
      human: [`${conv.value?.agentName || '客服'} 为你服务`, '人工客服，前面聊的都看得到'],
      closed: ['这次咨询结束了', conv.value?.agentName ? `${conv.value.agentName} 处理的` : ''],
    })[status.value],
)

const asked = computed(() => live.messages.some((m) => m.sender === 'customer'))

async function toHuman() {
  if (await confirm('转给人工客服？前面聊的客服都看得到，不用再说一遍。', '转人工')) transfer()
}
</script>

<template>
  <div class="head" :class="status">
    <div class="inner">
      <Avatar v-if="status === 'human'" :name="conv.agentName" :size="38" agent />
      <XiaoMan v-else :size="38" :busy="!!live.stream" />
      <div class="names" role="status">
        <div class="name ellipsis">{{ words[0] }}</div>
        <div class="sub ellipsis">{{ words[1] }}</div>
      </div>

      <span v-if="config.aiDemo" class="tag warn" title="没有接真的大模型，回答是按规则生成的">演示模式</span>
      <!-- 宽屏时左边一条里已经有“开始新的咨询”了 -->
      <Tap v-if="!wide && status === 'ai' && asked" class="icon-btn" aria-label="开始新的咨询" title="开始新的咨询" :disabled="!!live.busy" @click="startNew">
        <SvgIcon name="plus" :size="23" />
      </Tap>
      <Tap v-if="conv && status === 'ai'" class="btn small human" :disabled="!!live.busy" @click="toHuman"><SvgIcon name="human" :size="18" />转人工</Tap>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.head {
  flex: none;
  border-bottom: 1px solid $line;
  transition: background 0.3s;

  &.waiting,
  &.human {
    border-color: #b9d0dd;
    background: $agent-soft;

    .name {
      color: #1f4a62;
    }

    .sub {
      color: #43596a;
    }
  }
}

.inner {
  display: flex;
  align-items: center;
  gap: 10px;
  box-sizing: border-box;
  max-width: calc(#{$column} + 48px);
  height: 60px;
  margin: 0 auto;
  padding: 0 14px;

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

.human.btn {
  border-color: $agent;
  color: $agent;
}
</style>
