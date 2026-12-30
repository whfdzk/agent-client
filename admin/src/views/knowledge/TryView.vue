<script setup lang="ts">
import { ref } from 'vue'
import { adminApi } from '@/api/admin'
import type { Setting } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import PageFrame from '@/components/PageFrame.vue'
import SettingsPanel from '@/components/SettingsPanel.vue'
import ToneTag from '@/components/ToneTag.vue'
import VersionPick from '@/components/VersionPick.vue'
import { useRequest } from '@/composables/useRequest'
import { useAppStore } from '@/stores/app'
import { formatNumber, formatRate } from '@/utils/format'

// 试搜一下：不经过 AI，只看搜资料这一步搜到了什么。答得不对的时候先来这里查，多半是资料没搜到
const app = useAppStore()
const question = ref('')
const version = ref(app.version('kb'))
const asked = ref<{ question: string; version: number }>()

const { data, error, loading, run } = useRequest(() => adminApi.trySearch(asked.value!.question, asked.value!.version))

function search() {
  if (!question.value.trim()) return
  asked.value = { question: question.value.trim(), version: version.value }
  void run()
}

const isKbSetting = (s: Setting) => s.name.startsWith('kb.')

const rankText = (rank: number | null) => (rank === null ? '没进' : `第 ${rank}`)
</script>

<template>
  <PageFrame desc="只看搜资料这一步，不调模型、不花钱">
    <form class="ask" @submit.prevent="search">
      <el-input v-model="question" placeholder="像顾客一样问一句，例如 炸锅第一次用冒白烟正常吗" size="large" maxlength="200" clearable />
      <VersionPick v-model="version" label="用知识库的" :titles="['整篇塞', '切块按向量搜', '两路搜再排序']" />
      <el-button type="primary" size="large" native-type="submit" :disabled="!question.trim()" :loading="loading">搜</el-button>
    </form>

    <ErrorNotice v-if="error" :message="error" @retry="run()" />

    <section v-if="data" v-loading="loading" class="sheet">
      <p class="sum">
        <ToneTag :tone="data.enough ? 'ok' : 'mid'">{{ data.enough ? '资料够答' : '资料不够，会转人工' }}</ToneTag>
        <span class="num">把握 {{ formatRate(data.sure) }}，搜到 {{ data.hits.length }} 块，共 {{ formatNumber(data.tokens) }} token，用了 {{ data.took }} 毫秒</span>
      </p>
      <el-table :data="data.hits">
        <el-table-column type="index" label="排第" width="60" />
        <el-table-column label="搜到的这一块" min-width="420">
          <template #default="{ row }">
            <div>
              <RouterLink :to="`/knowledge/${row.docId}`">{{ row.title }}</RouterLink>
              <span v-if="row.section" class="muted"> · {{ row.section }}</span>
              <p class="plain text">{{ row.text }}</p>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="总分" width="90" align="right">
          <template #default="{ row }">{{ row.score.toFixed(3) }}</template>
        </el-table-column>
        <el-table-column label="关键词那路" width="110" align="right">
          <template #default="{ row }">
            <span :class="{ muted: row.keywordRank === null }">{{ rankText(row.keywordRank) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="向量那路" width="110" align="right">
          <template #default="{ row }">
            <span :class="{ muted: row.vectorRank === null }">{{ rankText(row.vectorRank) }}</span>
          </template>
        </el-table-column>
        <template #empty><EmptyHint title="一块都没搜到" desc="AI 这时不会硬答，会转人工" /></template>
      </el-table>
      <p class="muted small note">
        第 1 版是把整篇塞给模型，不分块也没有排名；第 2 版只有向量一路；第 3 版两路都有，一路漏掉的另一路可能找得到。
      </p>
    </section>
    <EmptyHint v-else-if="!loading && !error" title="问一句试试" desc="同一句话换三个版本各搜一遍，差别最明显" />

    <section class="sheet settings">
      <h2>搜资料的设置</h2>
      <SettingsPanel :show="isKbSetting" />
    </section>
  </PageFrame>
</template>

<style scoped lang="scss">
.ask {
  display: flex;
  gap: 16px;
  align-items: center;
  margin-bottom: 16px;
}

.sum {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
}

.text {
  max-height: 130px;
  margin-top: 2px;
  overflow-y: auto;
  color: var(--ink-2);
}

.note {
  margin-top: 12px;
}

.settings {
  max-width: 720px;
  margin-top: 16px;

  h2 {
    margin-bottom: 6px;
  }
}
</style>
