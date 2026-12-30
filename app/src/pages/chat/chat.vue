<script setup>
/**
 * 聊天页，打开应用就是它。
 *   不带参数      正在进行的这次咨询
 *   ?conv=12      翻出以前的某一次，只能看
 */
import { computed, provide, reactive, ref, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import ConnBar from '../../components/base/ConnBar.vue'
import StateTip from '../../components/base/StateTip.vue'
import ChatHead from '../../components/chat/ChatHead.vue'
import Composer from '../../components/chat/Composer.vue'
import DocPanel from '../../components/chat/DocPanel.vue'
import MessageList from '../../components/chat/MessageList.vue'
import PastHead from '../../components/chat/PastHead.vue'
import RateCard from '../../components/chat/RateCard.vue'
import WaitingCard from '../../components/chat/WaitingCard.vue'
import WelcomeNote from '../../components/chat/WelcomeNote.vue'
import Shell from '../../components/shell/Shell.vue'
import { live, loadLive, openLive, watchLive } from '../../store/chat'
import { history, loadHistory } from '../../store/history'
import { session } from '../../store/session'
import { loadPast, newThread } from '../../store/thread'
import { useBackToClose } from '../../utils/back'
import { wide } from '../../utils/layout'
import { goLogin } from '../../utils/nav'
import { usePageActive } from '../../utils/page'

const pastId = ref(0) // 正在翻以前的哪一次，0 就是看正在进行的
const past = reactive(newThread())
const thread = computed(() => (pastId.value ? past : live))

onLoad((query) => {
  if (!session.token) return goLogin()
  pastId.value = Number(query.conv) || 0
  open()
})

async function open() {
  await openLive()
  if (!pastId.value) return
  // 从工单点进来的，可能正好是还没结束的这一次，那就直接接着聊
  if (pastId.value === live.conv?.id) {
    pastId.value = 0
    seen()
    return
  }
  if (!history.loaded) await loadHistory()
  await loadPast(past, pastId.value, history.list.find((c) => c.id === pastId.value))
}

const retry = () => (pastId.value ? open() : loadLive())

const readonly = computed(() => !!pastId.value || live.conv?.status === 'closed')
const noQuestion = computed(() => !live.pending.length && !live.messages.some((m) => m.sender === 'customer'))

// ---------- 有没有看到新消息 ----------

let active = false
let stopWatching = null
function seen() {
  if (active && !pastId.value) stopWatching ||= watchLive()
}
usePageActive(
  () => {
    active = true
    seen()
  },
  () => {
    active = false
    stopWatching?.()
    stopWatching = null
  },
)

// 排队时常会切去别的标签页，客服回了就把条数写到浏览器标签的标题上
watch(
  () => live.unseen,
  (n) => active && uni.setNavigationBarTitle({ title: n ? `(${n}) 有新回复 · 迅答` : '迅答 · 暖禾小家电' }),
)

// ---------- 看出处的原文 ----------

const cite = ref(null)
const closeCite = () => (cite.value = null)
const switchCite = (n) => (cite.value = { ...cite.value, n })

// 角标在很里层的组件里，一层层往外传太绕，直接把“打开原文”提供下去
provide('source', { now: cite, open: (c) => (cite.value = c) })

// 开始新的咨询以后，上一次的原文就收起来
watch(() => live.conv?.id, closeCite)
useBackToClose(() => !!session.token && !wide.value && !!cite.value, closeCite)
</script>

<template>
  <Shell v-if="session.token" tab="chat" :conv-id="pastId" :bar="!pastId">
    <div class="chat" :class="{ reading: cite }">
      <PastHead v-if="pastId" :conv="past.conv" />
      <ChatHead v-else />
      <ConnBar />

      <template v-if="thread.conv">
        <!-- key：换了一次咨询就整个重建，上一次的滚动位置不会带过来 -->
        <MessageList :key="thread.conv.id" :thread="thread" :readonly="readonly">
          <template #top><WelcomeNote v-if="!pastId" :questions="noQuestion && !readonly" /></template>
          <template #end>
            <WaitingCard v-if="thread.conv.status === 'waiting'" :conv="thread.conv" />
            <RateCard v-if="thread.conv.status === 'closed' && thread.messages.length" :conv="thread.conv" />
          </template>
        </MessageList>
        <Composer v-if="!pastId" />
      </template>
      <StateTip v-else-if="thread.error" :text="thread.error" action="再试一次" @action="retry" />
      <StateTip v-else loading text="正在打开" />
    </div>

    <DocPanel :cite="cite" @close="closeCite" @switch="switchCite" />
  </Shell>
</template>

<style lang="scss" scoped>
.chat {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;

  // 够宽时，原文滑出来就把聊天往左让一让，两边对着看；不够宽就盖住右边一部分
  @media (min-width: 1240px) {
    transition: padding-right 0.22s ease-out;

    &.reading {
      padding-right: $panel;
    }
  }
}
</style>
