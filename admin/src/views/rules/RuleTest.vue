<script setup lang="ts">
import { ref } from 'vue'
import { adminApi } from '@/api/admin'
import ErrorNotice from '@/components/ErrorNotice.vue'
import { useRequest } from '@/composables/useRequest'

// 写一句顾客会说的话，看碰到哪条规则。改完规则在这里试一下再走
const text = ref('')
const { data, error, loading, run } = useRequest(() => adminApi.testRule(text.value.trim()))

function test() {
  if (text.value.trim()) void run()
}
</script>

<template>
  <h2>试一句话</h2>
  <form @submit.prevent="test">
    <el-input v-model="text" maxlength="200" placeholder="例如 炸锅冒了好多黑烟" aria-label="试一句话" clearable />
    <el-button type="primary" native-type="submit" :disabled="!text.trim()" :loading="loading">试</el-button>
  </form>
  <ErrorNotice v-if="error" class="result" :message="error" @retry="run()" />
  <p v-else-if="data" class="result" :class="data.level" aria-live="polite">
    <template v-if="data.level === 'none'">没碰到规则。AI 会去搜资料，搜不到才转人工。</template>
    <template v-else>
      碰到了“<b>{{ data.rule }}</b>”，因为有“<b>{{ data.word }}</b>”，归到{{ data.category }}类。
      {{ data.level === 'high' ? '马上转人工，AI 不答。' : 'AI 先答，再提醒可以转人工。' }}
    </template>
  </p>
</template>

<style scoped lang="scss">
h2 {
  margin-bottom: 10px;
}

form {
  display: flex;
  gap: 8px;
}

.result {
  margin: 12px 0 0;
}

p {
  padding: 9px 12px;
  font-size: 13px;
  background: var(--sunk);
  border-radius: 3px;

  &.high {
    color: var(--high);
    background: var(--high-wash);
  }

  &.mid {
    color: var(--mid);
    background: var(--mid-wash);
  }
}
</style>
