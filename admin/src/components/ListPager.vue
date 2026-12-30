<script setup lang="ts">
// 表格下面那一行：左边总数，右边翻页。一页就装得下时只留总数
defineProps<{ total: number; unit: string }>()
const page = defineModel<number>('page', { required: true })
const size = defineModel<number>('size', { required: true })
</script>

<template>
  <div class="pager">
    <span class="num">共 {{ total.toLocaleString('zh-CN') }} {{ unit }}</span>
    <el-pagination
      v-if="total > Math.min(size, 20)"
      v-model:current-page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      layout="sizes, prev, pager, next"
    />
  </div>
</template>

<style scoped lang="scss">
.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 32px;
  margin-top: 12px;
  color: var(--ink-3);
  font-size: 13px;
}
</style>
