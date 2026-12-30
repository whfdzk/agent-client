<script setup lang="ts">
import { watch } from 'vue'
import { agentApi } from '@/api/agent'
import ErrorNotice from '@/components/ErrorNotice.vue'
import { useRequest } from '@/composables/useRequest'
import ChatThread from './ChatThread.vue'

// 从右边拉出来看某一次咨询的整段对话，只看不能回。打开以后停在 messageId 那一句
const props = defineProps<{ target: { convId: number; messageId?: number } | null }>()
const emit = defineEmits<{ close: [] }>()

const { data, error, loading, run } = useRequest(() => agentApi.conv(props.target!.convId))

watch(
  () => props.target,
  (target) => {
    data.value = undefined // 先清掉上一段，免得闪一下别人的对话
    if (target) void run()
  },
)
</script>

<template>
  <el-drawer :model-value="target !== null" size="min(680px, 60vw)" @close="emit('close')">
    <template #header>
      <span>
        <b>{{ data?.conv.customerName ?? '对话' }}</b>
        <span v-if="data" class="muted small">　{{ data.conv.title }}</span>
      </span>
    </template>
    <div v-loading="loading" class="inner">
      <ErrorNotice v-if="error" :message="error" @retry="run()" />
      <ChatThread v-if="data" :messages="data.messages" :focus-id="target?.messageId" />
    </div>
  </el-drawer>
</template>

<style scoped>
.inner {
  display: grid;
  /* 高度钉死成抽屉那么高，对话才会在里面自己滚动 */
  grid-template-rows: minmax(0, 1fr);
  height: 100%;
  background: var(--bg);
}
</style>
