<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Ticket } from '@/api/types'
import OrderBrief from '@/components/chat/OrderBrief.vue'
import EmptyHint from '@/components/EmptyHint.vue'
import PickOne from '@/components/PickOne.vue'
import HandoffNotes from '@/components/ticket/HandoffNotes.vue'
import RefundPanel from '@/components/ticket/RefundPanel.vue'
import KnowledgeSearch from './KnowledgeSearch.vue'
import type { Stage, WorkspaceData } from './useWorkspace'

// 右栏：退款申请单一直钉在最上面，下面在前情、订单、查资料之间切换
const props = defineProps<{ data: WorkspaceData; stage: Stage; canReply: boolean }>()
defineEmits<{ handled: [ticket: Ticket]; insert: [text: string] }>()

const tab = ref<'handoff' | 'orders' | 'search'>('handoff')
const tabs = computed(() => [
  { value: 'handoff' as const, label: '前情' },
  { value: 'orders' as const, label: '订单', count: props.data.orders.length },
  { value: 'search' as const, label: '查资料' },
])
</script>

<template>
  <aside>
    <RefundPanel
      v-if="data.ticket.refund"
      class="refund"
      :refund="data.ticket.refund"
      :can-handle="stage === 'mine'"
      @handled="$emit('handled', $event)"
    />
    <PickOne v-model="tab" class="tabs" label="右栏看什么" :options="tabs" />

    <div class="scroll">
      <template v-if="tab === 'handoff'">
        <HandoffNotes v-if="data.ticket.handoff" :handoff="data.ticket.handoff" />
        <EmptyHint v-else title="没有前情" :desc="data.ticket.refund ? '这是退款申请单，看上面的申请就行' : '第 3 版转人工才会把前情一起带过来，先看中间的对话吧'" />
      </template>

      <div v-else-if="tab === 'orders'" class="orders">
        <OrderBrief v-for="order in data.orders" :key="order.id" :order="order" />
        <EmptyHint v-if="!data.orders.length" title="这位顾客没有订单" />
      </div>

      <!-- 用 v-show：切去看一眼订单再回来，搜到的还在 -->
      <div v-show="tab === 'search'">
        <KnowledgeSearch :can-insert="canReply" @insert="$emit('insert', $event)" />
      </div>
    </div>
  </aside>
</template>

<style scoped lang="scss">
aside {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  padding: 12px 0 0;
  background: var(--surface);
  border-left: 1px solid var(--line);
}

.refund,
.tabs {
  flex: none;
  margin: 0 16px;
}

.tabs {
  align-self: flex-start;
}

.scroll {
  flex: 1;
  min-height: 0;
  padding: 2px 16px 20px;
  overflow-y: auto;
}

.orders {
  display: grid;
  gap: 8px;
}
</style>
