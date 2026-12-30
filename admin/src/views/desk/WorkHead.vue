<script setup lang="ts">
import RiskTag from '@/components/RiskTag.vue'
import { useNow } from '@/composables/useNow'
import DueText from './DueText.vue'
import type { Stage, WorkspaceData } from './useWorkspace'

// 中栏最上面：这是谁、为什么转过来、还剩多久，以及能做的事
defineProps<{ data: WorkspaceData; stage: Stage; canReply: boolean; busyKey: string | number | null }>()
defineEmits<{ take: []; done: []; back: [] }>()

const now = useNow()
</script>

<template>
  <header>
    <div class="who">
      <div class="line">
        <strong class="ellipsis">{{ data.ticket.customerName }}</strong>
        <RiskTag v-if="data.ticket.risk !== 'low'" :risk="data.ticket.risk" />
        <DueText v-if="stage !== 'done'" class="due" :due-at="data.ticket.dueAt" :now="now" />
      </div>
      <p class="ellipsis" :title="data.ticket.reason">
        <span class="num">{{ data.ticket.id }}</span> 号工单 · {{ data.ticket.reason || data.ticket.title }}
      </p>
    </div>

    <div class="tools">
      <el-button v-if="stage === 'open'" type="primary" :loading="busyKey === data.ticket.id" @click="$emit('take')">
        接单
      </el-button>
      <template v-else-if="stage === 'mine'">
        <el-button
          v-if="canReply && !data.ticket.refund"
          :loading="busyKey === 'back'"
          title="AI 本来能答、误转过来的，点这个"
          @click="$emit('back')"
        >
          交还给 AI
        </el-button>
        <!-- 退款没处理完不能直接结：同意或拒绝以后，工单会自己结掉 -->
        <el-button v-if="data.ticket.refund?.status !== 'pending'" type="primary" @click="$emit('done')">结单</el-button>
      </template>
    </div>
  </header>
</template>

<style scoped lang="scss">
header {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  min-height: 58px;
  padding: 7px 20px;
  border-bottom: 1px solid var(--line);
}

.who {
  min-width: 0;
}

.line {
  display: flex;
  gap: 8px;
  align-items: center;
}

strong {
  font-size: 16px;
}

.due {
  flex: none;
  color: var(--ink-2);
  font-size: 13px;
}

p {
  color: var(--ink-3);
  font-size: 13px;
}

.tools {
  flex: none;
}
</style>
