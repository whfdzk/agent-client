<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { onBeforeRouteLeave, onBeforeRouteUpdate, useRoute, useRouter } from 'vue-router'
import { adminApi } from '@/api/admin'
import type { Doc, DocForm } from '@/api/types'
import ErrorNotice from '@/components/ErrorNotice.vue'
import PageFrame from '@/components/PageFrame.vue'
import TicketDrawer from '@/components/ticket/TicketDrawer.vue'
import { useAction } from '@/composables/useAction'
import { useRequest } from '@/composables/useRequest'
import { askConfirm } from '@/utils/confirm'
import { formatTime } from '@/utils/format'
import { DOC_SOURCE_LABEL } from '@/utils/labels'
import DocFields from './DocFields.vue'
import DocStatusTag from './DocStatusTag.vue'
import SectionPreview from './SectionPreview.vue'
import SimilarDocs from './SimilarDocs.vue'

// 一篇文章的页面。/knowledge/new 写新的；/knowledge/25 看和改；25 是等审核的草稿时，右边换成对照旧文章
const route = useRoute()
const router = useRouter()
const docId = computed(() => Number(route.params.id) || null)

const { data, error, loading, run } = useRequest(() => adminApi.doc(docId.value!))
const doc = computed(() => data.value?.doc)
const isDraft = computed(() => doc.value?.status === 'draft')
/** 作废的和没通过的只能看，要改先重新启用 */
const readonly = computed(() => doc.value?.status === 'obsolete' || doc.value?.status === 'rejected')

const form = ref<DocForm>(emptyForm())
const replaces = ref<number[]>([])

function emptyForm(): DocForm {
  // 从“没找到的问题”点“写一篇”过来时，问题会带在地址里，直接当标题
  const title = typeof route.query.title === 'string' ? route.query.title.slice(0, 60) : ''
  return { title, category: '商品使用', productId: null, content: '' }
}

const formOf = ({ title, category, productId, content }: Doc): DocForm => ({ title, category, productId, content })

/** 刚打开时是什么样，拿来和现在比，就知道有没有没保存的 */
const original = ref('')
const changed = computed(() => JSON.stringify(form.value) !== original.value)
const complete = computed(() => form.value.title.trim() !== '' && form.value.content.trim() !== '')

function fill(value: DocForm) {
  form.value = value
  replaces.value = []
  original.value = JSON.stringify(value)
}

watch(
  docId,
  (id) => {
    data.value = undefined
    fill(emptyForm())
    if (id) void run()
  },
  { immediate: true },
)
watch(doc, (value) => value && fill(formOf(value)))

// ---------- 能做的几件事 ----------
const { busyKey, act } = useAction()

async function save() {
  if (!docId.value) {
    let created: Doc | undefined
    const ok = await act('save', async () => (created = await adminApi.addDoc(form.value)), '发布了，AI 现在就会用')
    if (!ok || !created) return
    original.value = JSON.stringify(form.value)
    void router.replace(`/knowledge/${created.id}`)
  } else if (await act('save', () => adminApi.updateDoc(docId.value!, form.value), '保存了，已经重新切块')) {
    void run({ silent: true })
  }
}

async function publish() {
  const count = replaces.value.length
  const sure = await askConfirm({
    title: count ? `通过这篇，同时作废 ${count} 篇旧的？` : '通过这篇草稿？',
    message: count
      ? '通过以后 AI 马上会用新的说法，勾上的旧文章不再被搜到。作废的还留着，以后能重新启用。'
      : '通过以后 AI 马上会用。没有勾旧文章，确认一下右边没有说法冲突的。',
    confirmText: count ? '通过并作废旧的' : '通过',
  })
  if (!sure) return
  if (await act('publish', () => adminApi.publishDoc(docId.value!, form.value, replaces.value), '通过了，再问同样的问题 AI 就会答')) {
    void run({ silent: true })
  }
}

async function reject() {
  const sure = await askConfirm({
    title: '不通过？',
    message: '草稿不会进知识库。工单和对话都还在，以后可以再写。',
    confirmText: '不通过',
    danger: true,
  })
  if (!sure) return
  if (await act('reject', () => adminApi.rejectDoc(docId.value!), '没有通过')) void run({ silent: true })
}

async function obsolete() {
  const sure = await askConfirm({
    title: '作废这篇？',
    message: 'AI 不会再搜到它。文章还留着，以后能重新启用。',
    confirmText: '作废',
    danger: true,
  })
  if (sure && (await act('obsolete', () => adminApi.obsoleteDoc(docId.value!), '作废了'))) void run({ silent: true })
}

async function restore() {
  if (await act('restore', () => adminApi.restoreDoc(docId.value!), '重新启用了')) void run({ silent: true })
}

// ---------- 改了没保存就要走，先问一句 ----------
async function leaveCheck() {
  if (!changed.value || readonly.value) return true
  return askConfirm({ title: '改的还没保存', message: '现在离开，刚才改的就没了。', confirmText: '不要了，离开', danger: true })
}
onBeforeRouteLeave(leaveCheck)
onBeforeRouteUpdate(leaveCheck)

const openedTicket = ref<number | null>(null)
</script>

<template>
  <PageFrame :title="docId ? (isDraft ? '审核草稿' : '文章') : '写一篇'" back="/knowledge">
    <template #tools>
      <template v-if="!docId">
        <el-button type="primary" :disabled="!complete" :loading="busyKey === 'save'" @click="save">发布</el-button>
      </template>
      <template v-else-if="isDraft">
        <el-button :loading="busyKey === 'reject'" @click="reject">不通过</el-button>
        <el-button type="primary" :disabled="!complete" :loading="busyKey === 'publish'" @click="publish">
          {{ replaces.length ? `通过，作废旧的 ${replaces.length} 篇` : '通过' }}
        </el-button>
      </template>
      <el-button v-else-if="readonly" type="primary" :loading="busyKey === 'restore'" @click="restore">重新启用</el-button>
      <template v-else-if="doc">
        <el-button :loading="busyKey === 'obsolete'" @click="obsolete">作废</el-button>
        <el-button type="primary" :disabled="!changed || !complete" :loading="busyKey === 'save'" @click="save">保存</el-button>
      </template>
    </template>

    <ErrorNotice v-if="error" :message="error" @retry="run()" />

    <div v-if="doc" class="facts small">
      <DocStatusTag :status="doc.status" />
      <span>{{ DOC_SOURCE_LABEL[doc.source] }}</span>
      <span class="num">改于 {{ formatTime(doc.updatedAt) }}</span>
      <span v-if="!isDraft" class="num">被引用 {{ doc.hits }} 次</span>
      <span v-if="doc.replacedBy">被<RouterLink :to="`/knowledge/${doc.replacedBy}`">这一篇</RouterLink>代替了</span>
    </div>

    <!-- 从工单来的，把工单摆出来：客服当时怎么说的，是判断草稿对不对的依据 -->
    <section v-if="data?.ticket" class="origin">
      <p class="plain">
        <b>来自 {{ data.ticket.id }} 号工单</b>：{{ data.ticket.title }}<br />
        <b>{{ data.ticket.agentName ?? '客服' }}是这么解决的</b>：{{ data.ticket.resolution || '没有写' }}
      </p>
      <button type="button" class="text-btn small" @click="openedTicket = data.ticket.id">看当时的对话</button>
    </section>

    <div v-if="!docId || doc || loading" v-loading="loading && !doc" class="two">
      <section class="sheet"><DocFields v-model="form" :disabled="readonly" /></section>
      <section v-if="isDraft" class="sheet"><SimilarDocs v-model="replaces" :docs="data?.similar ?? []" /></section>
      <section v-else class="sheet"><SectionPreview :content="form.content" /></section>
    </div>
    <section v-if="isDraft" class="sheet below"><SectionPreview :content="form.content" /></section>

    <TicketDrawer :ticket-id="openedTicket" @close="openedTicket = null" />
  </PageFrame>
</template>

<style scoped lang="scss">
.facts {
  display: flex;
  gap: 16px;
  align-items: center;
  margin-bottom: 12px;
  color: var(--ink-3);
}

.origin {
  display: flex;
  gap: 24px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
  padding: 10px 16px;
  font-size: 13px;
  background: var(--brand-wash);
  border: 1px solid var(--brand-line);
  border-radius: 4px;

  .text-btn {
    flex: none;
  }
}

.two {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  align-items: start;
}

.below {
  margin-top: 16px;
}
</style>
