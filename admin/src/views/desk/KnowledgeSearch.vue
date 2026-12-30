<script setup lang="ts">
import { ref } from 'vue'
import { agentApi } from '@/api/agent'
import type { SearchHit } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import SearchBox from '@/components/SearchBox.vue'
import { useRequest } from '@/composables/useRequest'

// 客服自己翻资料。点“插进回复”把那一段放进回复框
defineProps<{ canInsert: boolean }>()
defineEmits<{ insert: [text: string] }>()

const keyword = ref('')
const { data: hits, error, loading, run } = useRequest(() => agentApi.search(keyword.value.trim()))

function search() {
  if (keyword.value.trim()) void run()
  else hits.value = undefined
}

const keyOf = (hit: SearchHit, i: number) => `${hit.docId}-${hit.section}-${i}`
</script>

<template>
  <SearchBox v-model="keyword" class="box" placeholder="搜知识库，例如 滤网多久换" @search="search" />
  <ErrorNotice v-if="error" :message="error" @retry="run()" />
  <div v-loading="loading" class="list">
    <article v-for="(hit, i) in hits" :key="keyOf(hit, i)">
      <h3>{{ hit.title }}</h3>
      <span v-if="hit.section" class="muted small">{{ hit.section }}</span>
      <p class="plain">{{ hit.text }}</p>
      <button v-if="canInsert" type="button" class="text-btn small" @click="$emit('insert', hit.text)">插进回复</button>
    </article>
    <EmptyHint v-if="hits && !hits.length" title="没有搜到" desc="换个说法试试。真没有的话，结单时可以勾上“教给 AI”" />
  </div>
</template>

<style scoped lang="scss">
.box {
  width: 100%;
  margin-bottom: 10px;
}

.list {
  min-height: 60px;
}

article {
  padding: 10px 0;
  border-top: 1px solid var(--line-soft);

  &:first-child {
    border-top: 0;
  }

  p {
    margin: 3px 0 4px;
    color: var(--ink-2);
    font-size: 13px;
  }
}
</style>
