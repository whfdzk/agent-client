<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { adminApi } from '@/api/admin'
import ConversationDrawer from '@/components/chat/ConversationDrawer.vue'
import CountBars from '@/components/CountBars.vue'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import FigureStrip, { type Figure } from '@/components/FigureStrip.vue'
import PageFrame from '@/components/PageFrame.vue'
import PickOne from '@/components/PickOne.vue'
import { useRequest } from '@/composables/useRequest'
import { formatNumber, formatRate, formatTime } from '@/utils/format'

const DAYS = [
  { value: 7, label: '最近 7 天' },
  { value: 14, label: '14 天' },
  { value: 30, label: '30 天' },
]
const days = ref(7)
const { data, error, loading, run } = useRequest(() => adminApi.quality(days.value))
watch(days, () => run(), { immediate: true })

const figures = computed<Figure[]>(() => {
  if (!data.value) return []
  const { answers, up, down, transferred } = data.value
  const voted = up + down
  return [
    {
      label: '点过的里面，说有用的',
      value: voted ? formatRate(up / voted) : '—',
      note: voted ? `${answers} 句回答，${voted} 句有人点` : '还没有人点过有用或没用',
      main: true,
    },
    { label: 'AI 回答', value: formatNumber(answers) },
    { label: '点了有用', value: formatNumber(up) },
    { label: '点了没用', value: formatNumber(down), tone: down ? 'high' : undefined },
    { label: '转了人工', value: formatNumber(transferred) },
  ]
})

/** 点开一句没用的回答，看当时整段对话，停在那一句 */
const opened = ref<{ convId: number; messageId: number } | null>(null)
</script>

<template>
  <PageFrame desc="顾客点的有用没用、为什么转人工、哪些问题没找到资料">
    <template #tools><PickOne v-model="days" label="看几天" :options="DAYS" /></template>

    <ErrorNotice v-if="error" :message="error" @retry="run()" />
    <div v-if="loading && !data" v-loading="true" class="first-load" />

    <div v-if="data" v-loading="loading">
      <FigureStrip :figures="figures" />

      <div class="grid">
        <section class="sheet bad">
          <h2>被点了“没用”的回答</h2>
          <ul v-if="data.bad.length">
            <li v-for="item in data.bad" :key="item.messageId">
              <p class="q plain">{{ item.question || '（没有记下问题）' }}</p>
              <p class="a plain">{{ item.answer }}</p>
              <footer class="small">
                <span class="muted num">{{ formatTime(item.at) }}</span>
                <span v-if="item.citations.length" class="muted ellipsis">
                  用的资料：{{ item.citations.map((c) => c.title).join('、') }}
                </span>
                <span v-else class="muted">没有用到资料</span>
                <button type="button" class="text-btn" @click="opened = { convId: item.convId, messageId: item.messageId }">
                  看当时的对话
                </button>
              </footer>
            </li>
          </ul>
          <EmptyHint v-else title="没有被点过没用" desc="顾客在回答下面点了“没用”，会出现在这里" />
        </section>

        <div class="side">
          <section class="sheet">
            <h2>知识库里没找到的问题</h2>
            <ul v-if="data.missed.length" class="rows">
              <li v-for="item in data.missed" :key="item.question">
                <span class="plain">{{ item.question }}</span>
                <span class="num muted">{{ item.count }} 次</span>
                <RouterLink :to="{ path: '/knowledge/new', query: { title: item.question } }">写一篇</RouterLink>
              </li>
            </ul>
            <EmptyHint v-else title="都找到了" />
          </section>

          <section class="sheet">
            <h2>为什么转人工</h2>
            <CountBars
              v-if="data.reasons.length"
              :rows="data.reasons.map((r) => ({ label: r.reason, count: r.count }))"
              unit="次"
            />
            <EmptyHint v-else title="还没有转过人工" />
          </section>

          <section class="sheet">
            <h2>用得最多的资料</h2>
            <ul v-if="data.hotDocs.length" class="rows">
              <li v-for="doc in data.hotDocs" :key="doc.id">
                <RouterLink class="ellipsis" :to="`/knowledge/${doc.id}`">{{ doc.title }}</RouterLink>
                <span class="num muted">被引用 {{ doc.hits }} 次</span>
              </li>
            </ul>
            <EmptyHint v-else title="还没有引用过资料" />
          </section>
        </div>
      </div>
    </div>

    <ConversationDrawer :target="opened" @close="opened = null" />
  </PageFrame>
</template>

<style scoped lang="scss">
.first-load {
  height: 360px;
}

.grid {
  display: grid;
  grid-template-columns: minmax(0, 3fr) minmax(0, 2fr);
  gap: 16px;
  align-items: start;
  margin-top: 16px;
}

.side {
  display: grid;
  gap: 16px;
}

h2 {
  margin-bottom: 10px;
}

.bad li {
  padding: 12px 0;
  border-top: 1px solid var(--line-soft);

  &:first-child {
    padding-top: 0;
    border-top: 0;
  }
}

.q {
  font-weight: 600;
}

.a {
  margin: 4px 0 6px;
  padding: 7px 12px;
  background: var(--ai-wash);
  border-left: 3px solid var(--ai-line);
}

footer {
  display: flex;
  gap: 14px;

  button {
    flex: none;
    margin-left: auto;
  }
}

.rows li {
  display: flex;
  gap: 14px;
  align-items: baseline;
  padding: 6px 0;
  font-size: 13px;
  border-top: 1px solid var(--line-soft);

  &:first-child {
    border-top: 0;
  }

  > :first-child {
    flex: 1;
    min-width: 0;
  }

  > :not(:first-child) {
    flex: none;
  }
}
</style>
