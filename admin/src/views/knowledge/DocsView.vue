<script setup lang="ts">
import { computed, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi, type DocFilters } from '@/api/admin'
import type { DocSource } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import ListPager from '@/components/ListPager.vue'
import PageFrame from '@/components/PageFrame.vue'
import PickOne from '@/components/PickOne.vue'
import SearchBox from '@/components/SearchBox.vue'
import { useAction } from '@/composables/useAction'
import { usePagedList } from '@/composables/usePagedList'
import { askConfirm } from '@/utils/confirm'
import { formatTime } from '@/utils/format'
import { DOC_CATEGORIES, DOC_SOURCE_LABEL } from '@/utils/labels'
import DocStatusTag from './DocStatusTag.vue'

const router = useRouter()

const filters = reactive<DocFilters>({ status: 'published', category: undefined, source: undefined })
const { pager, keyword, result, list, total, loading, error, search, reload } = usePagedList(adminApi.docs, filters)

const counts = computed(() => result.value?.counts)
const statuses = computed(() => [
  { value: 'draft' as const, label: '等审核', count: counts.value?.draft },
  { value: 'published' as const, label: '在用', count: counts.value?.published },
  { value: 'obsolete' as const, label: '作废', count: counts.value?.obsolete },
  { value: 'rejected' as const, label: '没通过', count: counts.value?.rejected },
  { value: undefined, label: '全部' },
])

const { busyKey, act } = useAction()

async function reindex() {
  const sure = await askConfirm({
    title: '全部重新切块？',
    message: '把在用的文章都重新切成小块、重新算向量。换了向量模型以后要做一次，平时改文章会自动处理，不用点。',
    confirmText: '重新切块',
  })
  if (sure) await act('reindex', adminApi.reindex, '重新切好了')
}
</script>

<template>
  <PageFrame desc="AI 只照着“在用”的文章回答">
    <template #tools>
      <el-button :loading="busyKey === 'reindex'" @click="reindex">全部重新切块</el-button>
      <el-button type="primary" @click="router.push('/knowledge/new')">写一篇</el-button>
    </template>

    <ErrorNotice v-if="error" :message="error" @retry="reload()" />

    <button
      v-if="counts?.draft && filters.status !== 'draft'"
      type="button"
      class="todo"
      @click="filters.status = 'draft'"
    >
      有 <b class="num">{{ counts.draft }}</b> 篇草稿等审核，客服结单时教给 AI 的，审过才会用
    </button>

    <div class="filters">
      <PickOne v-model="filters.status" label="状态" :options="statuses" />
      <el-select v-model="filters.category" clearable placeholder="全部分类" aria-label="分类">
        <el-option v-for="c in DOC_CATEGORIES" :key="c" :label="c" :value="c" />
      </el-select>
      <el-select v-model="filters.source" clearable placeholder="全部来源" aria-label="来源">
        <el-option v-for="(label, value) in DOC_SOURCE_LABEL" :key="value" :label="label" :value="value" />
      </el-select>
      <SearchBox v-model="keyword" class="search" placeholder="搜标题或正文" @search="search" />
    </div>

    <div class="sheet">
      <el-table
        v-loading="loading"
        class="is-clickable"
        :data="list"
        @row-click="(row) => router.push(`/knowledge/${row.id}`)"
      >
        <el-table-column label="标题" min-width="280" show-overflow-tooltip>
          <template #default="{ row }">
            <RouterLink class="title" :to="`/knowledge/${row.id}`" @click.stop>{{ row.title }}</RouterLink>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="86">
          <template #default="{ row }"><DocStatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="分类" prop="category" width="96" />
        <el-table-column label="讲的商品" width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.productName ?? '通用' }}</template>
        </el-table-column>
        <el-table-column label="来源" width="110">
          <template #default="{ row }">{{ DOC_SOURCE_LABEL[row.source as DocSource] }}</template>
        </el-table-column>
        <el-table-column label="切成几块" prop="chunks" width="86" align="right" />
        <el-table-column label="被引用" prop="hits" width="86" align="right" />
        <el-table-column label="改动时间" width="130" align="right">
          <template #default="{ row }">{{ formatTime(row.updatedAt) }}</template>
        </el-table-column>
        <template #empty>
          <EmptyHint
            :title="filters.status === 'draft' ? '没有等审核的' : '没有这样的文章'"
            :desc="filters.status === 'draft' ? '客服结单时勾了“教给 AI”，草稿会出现在这里' : '换个条件看看'"
          />
        </template>
      </el-table>
      <ListPager v-model:page="pager.page" v-model:size="pager.size" :total="total" unit="篇" />
    </div>
  </PageFrame>
</template>

<style scoped lang="scss">
.todo {
  width: 100%;
  margin-bottom: 14px;
  padding: 9px 16px;
  color: var(--mid);
  text-align: left;
  background: var(--mid-wash);
  border: 1px solid var(--mid-line);
  border-radius: 4px;
  cursor: pointer;

  &:hover {
    border-color: var(--mid);
  }
}

.filters {
  display: flex;
  gap: 12px;
  margin-bottom: 14px;

  .el-select {
    width: 130px;
  }

  .search {
    margin-left: auto;
  }
}

.title {
  color: var(--ink);
  text-decoration: none;

  &:hover {
    color: var(--brand);
    text-decoration: underline;
  }
}
</style>
