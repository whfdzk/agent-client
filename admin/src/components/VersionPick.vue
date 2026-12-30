<script setup lang="ts">
// 选第几版。titles 是每一版的名字，鼠标放上去能看到
defineProps<{ label: string; titles?: string[] }>()
const version = defineModel<number>({ required: true })
</script>

<template>
  <div class="versions">
    <span>{{ label }}</span>
    <el-radio-group v-model="version" :aria-label="label">
      <el-radio-button v-for="v in 3" :key="v" :value="v" :title="titles?.[v - 1]">第 {{ v }} 版</el-radio-button>
    </el-radio-group>
  </div>
</template>

<style scoped>
.versions {
  display: flex;
  gap: 10px;
  align-items: center;
  color: var(--ink-2);
  font-size: 13px;
  white-space: nowrap;
}
</style>
