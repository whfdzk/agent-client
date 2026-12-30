<script setup lang="ts">
import { MagicStick } from '@element-plus/icons-vue'
import { ElMessage, type InputInstance } from 'element-plus'
import { computed, nextTick, onMounted, ref } from 'vue'
import { agentApi } from '@/api/agent'
import type { Message } from '@/api/types'
import CitationList from '@/components/chat/CitationList.vue'
import ToneTag from '@/components/ToneTag.vue'
import { errorText } from '@/composables/useRequest'
import { useDeskStore } from '@/stores/desk'

// 回复框。父组件给它写了 :key="convId"，换一段对话就是一个新的，不会把写给甲的话发给乙
const props = defineProps<{ convId: number }>()
const emit = defineEmits<{ sent: [message: Message] }>()

const MAX = 500

const draft = useDeskStore().draftOf(props.convId)
const input = ref<InputInstance>()
const sending = ref(false)
const tooLong = computed(() => draft.text.length > MAX)
const canSend = computed(() => draft.text.trim() !== '' && !tooLong.value && !sending.value)

const focus = () => nextTick(() => input.value?.focus())
defineExpose({ focus })
onMounted(focus)

async function send() {
  if (!canSend.value) return
  sending.value = true
  try {
    emit('sent', await agentApi.send(props.convId, draft.text.trim()))
    draft.text = ''
    draft.suggestion = null
  } catch (e) {
    // 没发出去的话还留在框里，不用重打
    ElMessage.error(errorText(e))
  } finally {
    sending.value = false
    void focus()
  }
}

/** 回车发送，Shift 加回车换行。用拼音打字时按回车是在选字，这时不能发 */
function onEnter(event: Event | KeyboardEvent) {
  if (!(event instanceof KeyboardEvent) || event.isComposing || event.shiftKey) return
  event.preventDefault()
  void send()
}

/** 建议只填进框里，发不发、改不改都由客服决定，绝不自动发出去 */
async function suggest() {
  draft.thinking = true
  try {
    const result = await agentApi.suggest(props.convId)
    draft.suggestion = { demo: result.demo, citations: result.citations ?? [], before: draft.text }
    draft.text = result.text
    void focus()
  } catch (e) {
    ElMessage.error(errorText(e))
  } finally {
    draft.thinking = false
  }
}

function restore() {
  draft.text = draft.suggestion?.before ?? ''
  draft.suggestion = null
  void focus()
}
</script>

<template>
  <div class="reply">
    <div v-if="draft.suggestion" class="suggestion">
      <div class="line">
        <ToneTag tone="ai" solid>AI 建议</ToneTag>
        <ToneTag v-if="draft.suggestion.demo" tone="ai">演示模式</ToneTag>
        <span>已经填进下面，核对改好再发。</span>
        <button type="button" class="text-btn" @click="restore">
          {{ draft.suggestion.before ? '换回我写的' : '不用它' }}
        </button>
      </div>
      <CitationList v-if="draft.suggestion.citations.length" :citations="draft.suggestion.citations" />
      <p v-else class="warn">这条没有用到知识库里的资料，说的对不对要自己把关。</p>
    </div>

    <el-input
      ref="input"
      v-model="draft.text"
      type="textarea"
      :autosize="{ minRows: 3, maxRows: 9 }"
      resize="none"
      placeholder="回复顾客"
      aria-label="回复顾客"
      @keydown.enter="onEnter"
    />

    <div class="line">
      <button type="button" class="ask" :disabled="draft.thinking" @click="suggest">
        <el-icon :class="{ 'is-loading': draft.thinking }"><MagicStick /></el-icon>
        {{ draft.thinking ? '正在想怎么回' : 'AI 建议' }}
      </button>
      <span class="hint num" :class="{ over: tooLong }">
        {{ draft.text.length > MAX - 100 ? `${draft.text.length} / ${MAX} 字` : '回车发送，Shift 加回车换行' }}
      </span>
      <el-button type="primary" :disabled="!canSend" :loading="sending" @click="send">发送</el-button>
    </div>
  </div>
</template>

<style scoped lang="scss">
.reply {
  display: grid;
  gap: 8px;
  padding: 10px 20px 14px;
  background: var(--surface);
  border-top: 1px solid var(--line);
}

.line {
  display: flex;
  gap: 8px;
  align-items: center;
}

.suggestion {
  max-height: 180px;
  padding: 7px 10px;
  overflow-y: auto;
  color: var(--ai);
  font-size: 13px;
  background: var(--ai-wash);
  border: 1px solid var(--ai-line);
  border-radius: 4px;

  .text-btn {
    margin-left: auto;
    color: var(--ai);
  }
}

.warn {
  color: var(--mid);
}

.ask {
  display: inline-flex;
  gap: 5px;
  align-items: center;
  height: 32px;
  padding: 0 14px;
  color: var(--ai);
  font-weight: 500;
  background: var(--ai-wash);
  border: 1px solid var(--ai-line);
  border-radius: 4px;
  cursor: pointer;

  &:hover:not(:disabled) {
    border-color: var(--ai);
  }

  &:disabled {
    cursor: progress;
  }
}

.hint {
  margin-left: auto;
  color: var(--ink-3);
  font-size: 12px;

  &.over {
    color: var(--high);
  }
}
</style>
