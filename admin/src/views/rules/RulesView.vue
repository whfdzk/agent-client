<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { adminApi } from '@/api/admin'
import type { Rule, Setting } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import PageFrame from '@/components/PageFrame.vue'
import SettingsPanel from '@/components/SettingsPanel.vue'
import ToneTag from '@/components/ToneTag.vue'
import { useAction } from '@/composables/useAction'
import { useRequest } from '@/composables/useRequest'
import { useAppStore } from '@/stores/app'
import { askConfirm } from '@/utils/confirm'
import RuleDialog from './RuleDialog.vue'
import RuleTest from './RuleTest.vue'

const app = useAppStore()
const { data: rules, error, loading, run } = useRequest(adminApi.rules)
onMounted(() => run())

const version = computed(() => app.version('handoff'))

const dialogOpened = ref(false)
const editing = ref<Rule | null>(null)
function open(rule: Rule | null) {
  editing.value = rule
  dialogOpened.value = true
}

const { busyKey, act } = useAction()

async function toggle(rule: Rule) {
  const { id, hits: _hits, ...form } = rule
  const enabled = rule.enabled ? 0 : 1
  const saved = await act(`toggle-${id}`, () => adminApi.updateRule(id, { ...form, enabled }), enabled ? '启用了' : '停用了')
  if (saved) void run({ silent: true })
}

async function remove(rule: Rule) {
  const sure = await askConfirm({
    title: `删掉“${rule.name}”？`,
    message: '删了不能恢复。只是暂时不想用的话，停用就行。',
    confirmText: '删掉',
    danger: true,
  })
  if (sure && (await act(`remove-${rule.id}`, () => adminApi.removeRule(rule.id), '删掉了'))) void run({ silent: true })
}

const wordsOf = (rule: Rule) => rule.words.split(/[,，]/).map((w) => w.trim()).filter(Boolean)
const isHandoffSetting = (s: Setting) => s.name.startsWith('handoff.')
</script>

<template>
  <PageFrame desc="人身安全、赔偿这类事，不能让 AI 自己拿主意">
    <template #tools><el-button type="primary" @click="open(null)">加一条规则</el-button></template>

    <p v-if="version !== 3" class="off">
      现在转人工跑的是第 {{ version }} 版，用不到这些规则。到<RouterLink to="/versions">方案切换</RouterLink>里换成第 3 版才生效。
    </p>
    <ErrorNotice v-if="error" :message="error" @retry="run()" />

    <div class="two">
      <section class="sheet">
        <el-table v-loading="loading && !rules" :data="rules" :row-class-name="({ row }) => (row.enabled ? '' : 'is-off')">
          <el-table-column label="规则" min-width="130" prop="name" />
          <el-table-column label="碰到了怎么办" width="140">
            <template #default="{ row }">
              <ToneTag :tone="row.level">{{ row.level === 'high' ? '马上转人工' : '答完提醒可转' }}</ToneTag>
            </template>
          </el-table-column>
          <el-table-column label="归类" prop="category" width="64" />
          <el-table-column label="说到这些词" min-width="260">
            <template #default="{ row }">
              <span v-for="word in wordsOf(row as Rule)" :key="word" class="word">{{ word }}</span>
            </template>
          </el-table-column>
          <el-table-column label="碰到过" width="78" align="right">
            <template #default="{ row }">{{ row.hits }} 次</template>
          </el-table-column>
          <el-table-column label="启用" width="68">
            <template #default="{ row }">
              <el-switch
                size="small"
                :model-value="Boolean(row.enabled)"
                :loading="busyKey === `toggle-${row.id}`"
                :aria-label="`启用${row.name}`"
                @change="toggle(row as Rule)"
              />
            </template>
          </el-table-column>
          <el-table-column label="" width="90" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="open(row as Rule)">改</el-button>
              <el-button link type="danger" :loading="busyKey === `remove-${row.id}`" @click="remove(row as Rule)">删</el-button>
            </template>
          </el-table-column>
          <template #empty><EmptyHint title="还没有规则" desc="至少该有一条管冒烟、漏电的" /></template>
        </el-table>
      </section>

      <div class="side">
        <section class="sheet"><RuleTest /></section>
        <section class="sheet">
          <h2>什么时候算答不了</h2>
          <SettingsPanel :show="isHandoffSetting" />
        </section>
      </div>
    </div>

    <RuleDialog v-model="dialogOpened" :rule="editing" @saved="run({ silent: true })" />
  </PageFrame>
</template>

<style scoped lang="scss">
.off {
  margin-bottom: 14px;
  padding: 9px 16px;
  color: var(--mid);
  background: var(--mid-wash);
  border: 1px solid var(--mid-line);
  border-radius: 4px;
}

.two {
  display: grid;
  grid-template-columns: minmax(0, 1fr) clamp(320px, 27vw, 420px);
  gap: 16px;
  align-items: start;
}

.side {
  display: grid;
  gap: 16px;
}

h2 {
  margin-bottom: 6px;
}

.word {
  display: inline-block;
  margin: 1px 5px 1px 0;
  padding: 0 6px;
  font-size: 12px;
  background: var(--sunk);
  border-radius: 3px;
}

:deep(.is-off) td:not(:nth-last-child(-n + 2)) {
  opacity: 0.5;
}
</style>
