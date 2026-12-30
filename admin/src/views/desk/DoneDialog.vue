<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, ref, watch } from 'vue'
import { agentApi } from '@/api/agent'
import type { Ticket } from '@/api/types'
import { errorText } from '@/composables/useRequest'
import { useAppStore } from '@/stores/app'

// 结单：写清楚怎么解决的，再决定要不要教给 AI
const props = defineProps<{ ticket: Ticket | null }>()
const opened = defineModel<boolean>({ required: true })
const emit = defineEmits<{ done: [] }>()

const app = useAppStore()
const resolution = ref('')
const learn = ref(false)
const saving = ref(false)

// 换了一张工单才清空。同一张不小心关掉再打开，写了一半的还在
watch(
  () => props.ticket?.id,
  () => {
    resolution.value = ''
    learn.value = false
  },
)

// 管理员随时可能切换方案，打开时问一下现在是第几版，下面的说明才对得上
watch(opened, (open) => open && void app.load())

/** “人教会它”三版的做法不一样，勾了以后会发生什么也不一样 */
const WHAT_HAPPENS: Record<number, string> = {
  1: '现在用的是第 1 版做法，不会自动写文章，要管理员有空了自己整理。',
  2: '现在用的是第 2 版做法，会照你写的内容生成一篇文章，不用审，马上进知识库。',
  3: '会照你写的内容生成一篇知识草稿，管理员审过以后，AI 就会答这个问题了。',
}
const whatHappens = computed(() => WHAT_HAPPENS[app.version('learn')])

function tellResult(draftId: number | null) {
  if (!learn.value) ElMessage.success('结单了')
  else if (draftId && app.version('learn') === 2) ElMessage.success('结单了，文章已经放进知识库')
  else if (draftId) ElMessage.success({ message: '结单了。知识草稿已经生成，等管理员审核', duration: 6000 })
  else ElMessage.warning({ message: '结单了，但没有生成知识草稿，可以请管理员写一篇', duration: 6000 })
}

async function submit() {
  if (!props.ticket || !resolution.value.trim()) return
  saving.value = true
  try {
    const { draftId } = await agentApi.done(props.ticket.id, resolution.value.trim(), learn.value)
    tellResult(draftId)
    opened.value = false
    emit('done')
  } catch (e) {
    ElMessage.error(errorText(e))
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog v-model="opened" title="结单" width="540px" :close-on-click-modal="false">
    <label for="resolution">怎么解决的</label>
    <el-input
      id="resolution"
      v-model="resolution"
      type="textarea"
      :rows="5"
      maxlength="1000"
      show-word-limit
      resize="none"
      placeholder="把结论写完整，别人只看这几句就能明白。例如：第一次用会冒一点白烟，是加热管上的保护油，空烧 10 分钟就没有了。冒黑烟或有焦味就马上断电，给他换新机。"
    />

    <el-checkbox v-model="learn" class="learn">教给 AI</el-checkbox>
    <p class="explain">
      {{ whatHappens }}<br />
      <b>要勾</b>：知识库里没有、以后还会有人问的。<br />
      <b>不要勾</b>：只跟这一位顾客有关的，比如查他的订单、改他的地址。
    </p>

    <template #footer>
      <el-button @click="opened = false">先不结</el-button>
      <el-button type="primary" :disabled="!resolution.trim()" :loading="saving" @click="submit">
        {{ saving && learn ? '正在结单、写草稿' : '结单' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
label {
  display: block;
  margin-bottom: 6px;
  color: var(--ink);
  font-weight: 500;
}

.learn {
  margin-top: 14px;
}

.explain {
  padding-left: 22px;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.75;

  b {
    color: var(--ink);
    font-weight: 600;
  }
}
</style>
