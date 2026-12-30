<script setup lang="ts">
import type { SimilarDoc } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import { formatRate } from '@/utils/format'

// 审核草稿时右边那一栏：库里在用的、可能讲同一件事的旧文章。
// 旧的不作废，库里就有两种说法，AI 这次搜到新的、下次搜到旧的，比没有答案还糟
defineProps<{ docs: SimilarDoc[] }>()
const replaces = defineModel<number[]>({ required: true })
</script>

<template>
  <h2>库里讲得差不多的 <span class="num">{{ docs.length }}</span> 篇</h2>
  <p v-if="docs.length" class="muted small">
    对着看一遍。说法和草稿冲突、或者已经过时的，勾上，草稿通过时它就作废。
  </p>
  <el-checkbox-group v-model="replaces">
    <article v-for="doc in docs" :key="doc.id" :class="{ out: replaces.includes(doc.id) }">
      <header>
        <h3>{{ doc.title }}</h3>
        <span class="muted small num">像 {{ formatRate(doc.score) }}</span>
      </header>
      <p class="plain">{{ doc.content }}</p>
      <el-checkbox :value="doc.id">这篇作废，用草稿代替</el-checkbox>
    </article>
  </el-checkbox-group>
  <EmptyHint v-if="!docs.length" title="没有讲得差不多的" desc="这是一件新的事，看看草稿写得对不对就行" />
</template>

<style scoped lang="scss">
.el-checkbox-group {
  display: grid;
  gap: 10px;
  margin-top: 10px;
  font-size: inherit;
  line-height: inherit;
}

article {
  padding: 10px 14px;
  border: 1px solid var(--line);
  border-radius: 4px;

  .plain {
    max-height: 220px;
    margin: 4px 0;
    overflow-y: auto;
    color: var(--ink-2);
    font-size: 13px;
  }
}

header {
  display: flex;
  gap: 12px;
  justify-content: space-between;

  span {
    flex: none;
  }
}

.out {
  background: var(--high-wash);
  border-color: var(--high-line);

  .plain {
    text-decoration: line-through;
    text-decoration-color: var(--high-line);
  }
}
</style>
