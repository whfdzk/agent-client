<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { findNav } from '@/router/nav'

// 除了工作台，每个页面都用它包一层：上面一行标题和按钮，下面是内容。
// 同一项里有两个页面的（知识库和试搜一下），另一个就写在标题旁边，点一下过去。
// 详情页传 title 和 back，标题前面会多一个返回。
const props = defineProps<{ title?: string; desc?: string; back?: string }>()

const route = useRoute()
const pages = computed(() => (props.title ? [] : (findNav(route.path)?.pages ?? [])))
</script>

<template>
  <header>
    <RouterLink v-if="back" :to="back" class="back">返回</RouterLink>
    <h1 v-if="title">{{ title }}</h1>
    <template v-for="page in pages" :key="page.path">
      <h1 v-if="page.path === route.path">{{ page.label }}</h1>
      <RouterLink v-else :to="page.path" class="other">{{ page.label }}</RouterLink>
    </template>
    <p v-if="desc" class="ellipsis" :title="desc">{{ desc }}</p>
    <div class="tools"><slot name="tools" /></div>
  </header>
  <div class="content"><slot /></div>
</template>

<style scoped lang="scss">
header {
  position: sticky;
  top: 0;
  z-index: 5;
  display: flex;
  gap: 16px;
  align-items: center;
  min-height: 56px;
  padding: 8px var(--page-side);
  background: var(--bg);
  border-bottom: 1px solid var(--line);
}

h1 {
  flex: none;
  max-width: 40vw;
  overflow: hidden;
  font-weight: 600;
  font-size: 18px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.other {
  flex: none;
  color: var(--ink-3);
  font-size: 15px;
  text-decoration: none;

  &:hover {
    color: var(--brand);
  }
}

.back {
  flex: none;
  padding-right: 16px;
  font-size: 13px;
  text-decoration: none;
  border-right: 1px solid var(--line);
}

p {
  min-width: 0;
  color: var(--ink-3);
  font-size: 13px;
}

.tools {
  display: flex;
  flex: none;
  gap: 10px;
  align-items: center;
  margin-left: auto;
}

.content {
  max-width: 1760px;
  padding: 20px var(--page-side) 40px;
}
</style>
