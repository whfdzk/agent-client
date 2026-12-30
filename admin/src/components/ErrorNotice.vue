<script setup lang="ts">
// 取数据失败时显示在页面里，带一个重试按钮。
// 不用弹一下就消失的提示：那样人回过神来，只看到一个空白页面，不知道发生了什么。
defineProps<{ message: string }>()
defineEmits<{ retry: [] }>()
</script>

<template>
  <div class="notice" role="alert">
    <span>{{ message }}</span>
    <el-button size="small" @click="$emit('retry')">再试一次</el-button>
  </div>
</template>

<style scoped lang="scss">
.notice {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  padding: 8px 14px;
  color: var(--high);
  background: var(--high-wash);
  border: 1px solid var(--high-line);
  border-radius: 4px;
}
</style>
