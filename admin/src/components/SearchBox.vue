<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'

// 搜索框：按回车、点清空都会触发 search
defineProps<{ placeholder: string }>()
defineEmits<{ search: [] }>()
const keyword = defineModel<string>({ required: true })
</script>

<template>
  <el-input
    v-model="keyword"
    class="search"
    clearable
    :prefix-icon="Search"
    :placeholder="placeholder"
    :aria-label="placeholder"
    @keyup.enter="$emit('search')"
    @clear="$emit('search')"
  />
</template>

<style scoped>
.search {
  width: 250px;
}
</style>
