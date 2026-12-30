<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { agentApi } from '@/api/agent'
import type { Ticket } from '@/api/types'
import ChatThread from '@/components/chat/ChatThread.vue'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import { useAction } from '@/composables/useAction'
import { errorText } from '@/composables/useRequest'
import { useAppStore } from '@/stores/app'
import { useDeskStore } from '@/stores/desk'
import { askConfirm } from '@/utils/confirm'
import ContextPanel from './ContextPanel.vue'
import DoneDialog from './DoneDialog.vue'
import QueuePanel from './QueuePanel.vue'
import ReplyBox from './ReplyBox.vue'
import { useWorkspace } from './useWorkspace'
import WorkHead from './WorkHead.vue'

const route = useRoute()
const router = useRouter()
const app = useAppStore()
const desk = useDeskStore()

// 选中了哪张写在地址里（/desk?ticket=31），刷新页面还在，也能把地址发给同事
const ticketId = computed(() => Number(route.query.ticket) || null)
const select = (id: number) => void router.replace({ path: '/desk', query: { ticket: id } })

const { data, error, loading, stage, canReply, run, reload, putMessage, putTicket } = useWorkspace(ticketId)

// 刚进工作台、什么都没选时，直接打开手上第一张
function openFirst() {
  const first = desk.mine[0]
  if (!ticketId.value && first) select(first.ticket.id)
}
onMounted(openFirst)
watch(() => desk.loaded, openFirst)

/** 做完一件会让列表变样的事，左栏和中间都重新取一遍 */
function refreshAll() {
  void desk.refresh()
  void reload()
}

// ---------- 接单 ----------
const takingId = ref<number | null>(null)

async function take(ticket: Ticket) {
  if (takingId.value !== null) return
  takingId.value = ticket.id
  try {
    await agentApi.take(ticket.id)
    ElMessage.success('接到了')
  } catch (e) {
    // 两个人同时点，后端只让一个成功，另一个会收到“被某某接走了”
    ElMessage.warning(errorText(e))
  } finally {
    takingId.value = null
  }
  if (ticketId.value !== ticket.id) select(ticket.id)
  refreshAll()
}

// ---------- 结单、交还、退款 ----------
const doneOpened = ref(false)
const { busyKey, act } = useAction()

async function handBack() {
  const sure = await askConfirm({
    title: '交还给 AI？',
    message: `这段对话会从你手上移走，顾客接着问的话由${app.botName}来答。误转过来的才这样做，问题没解决的请接着处理。`,
    confirmText: '交还给 AI',
  })
  if (sure && (await act('back', () => agentApi.back(ticketId.value!), `已经交还给${app.botName}`))) refreshAll()
}

function onRefundHandled(ticket: Ticket) {
  putTicket(ticket)
  refreshAll()
}

// ---------- 把资料插进回复框 ----------
const reply = ref<InstanceType<typeof ReplyBox>>()

function insert(text: string) {
  const draft = desk.draftOf(data.value!.conv!.id)
  draft.text = draft.text.trim() ? `${draft.text.trimEnd()}\n${text}` : text
  reply.value?.focus()
}

/** 不能回复时，框的位置写清楚为什么 */
const whyNoReply = computed(() => {
  if (stage.value === 'open') return '先看看前情，接单以后就能处理'
  if (stage.value === 'others') return `${data.value?.ticket.agentName ?? '别的客服'}在处理，你只能看`
  if (stage.value === 'done') return '这张工单已经结了'
  if (!data.value?.conv) return '这张工单没有对话，是顾客在订单页直接提交的，看右边处理'
  if (data.value.conv.status === 'ai') return `顾客还在和${app.botName}聊，不用你回话，看右边处理就行`
  return '这段对话不在你手上，看右边处理'
})
</script>

<template>
  <div class="desk">
    <QueuePanel :current="ticketId" :taking-id="takingId" @select="select" @take="take" />

    <section v-if="!ticketId" class="blank">
      <EmptyHint title="从左边选一张工单" desc="高风险的排在最前面，先接它" />
    </section>

    <section v-else v-loading="loading" class="work">
      <ErrorNotice v-if="error && !data" class="error" :message="error" @retry="run()" />
      <template v-if="data">
        <WorkHead
          :data="data"
          :stage="stage"
          :can-reply="canReply"
          :busy-key="takingId ?? busyKey"
          @take="take(data.ticket)"
          @done="doneOpened = true"
          @back="handBack"
        />
        <ChatThread :key="data.ticket.id" :messages="data.messages" />
        <ReplyBox
          v-if="canReply && data.conv"
          ref="reply"
          :key="data.conv.id"
          :conv-id="data.conv.id"
          @sent="putMessage"
        />
        <p v-else class="cannot">{{ whyNoReply }}</p>
      </template>
    </section>

    <ContextPanel
      v-if="data"
      :key="data.ticket.id"
      :data="data"
      :stage="stage"
      :can-reply="canReply"
      @handled="onRefundHandled"
      @insert="insert"
    />
    <aside v-else class="side-blank" />

    <DoneDialog v-model="doneOpened" :ticket="data?.ticket ?? null" @done="refreshAll" />
  </div>
</template>

<style scoped lang="scss">
.desk {
  display: grid;
  // 三栏跟着屏幕宽一起变，但左右两栏不能窄到看不清：1280 宽时大约是 256、640、308
  grid-template-rows: minmax(0, 1fr);
  grid-template-columns: clamp(256px, 17vw, 330px) minmax(0, 1fr) clamp(308px, 23vw, 440px);
  height: 100%;
}

.work {
  display: grid;
  // 标题多高算多高，对话占满剩下的，回复框贴着底
  grid-template-rows: auto minmax(0, 1fr) auto;
  min-width: 0;
  min-height: 0;
}

.blank {
  display: grid;
  place-items: center;
}

.error {
  align-self: start;
  margin: 16px 20px;
}

.cannot {
  padding: 14px 20px;
  color: var(--ink-2);
  text-align: center;
  background: var(--sunk);
  border-top: 1px solid var(--line);
}

.side-blank {
  background: var(--surface);
  border-left: 1px solid var(--line);
}
</style>
