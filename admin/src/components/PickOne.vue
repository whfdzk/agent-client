<script setup lang="ts" generic="T extends string | number | undefined">
// 几个里面选一个：连在一起的一排按钮，选中的是白底。value 是 undefined 的那一项就是“全部”
defineProps<{ options: { value: T; label: string; count?: number }[]; label: string }>()
const model = defineModel<T>()
</script>

<template>
  <div class="pick" role="group" :aria-label="label">
    <button
      v-for="option in options"
      :key="option.label"
      type="button"
      :aria-pressed="model === option.value"
      @click="model = option.value"
    >
      {{ option.label }}<span v-if="option.count !== undefined" class="num">{{ option.count }}</span>
    </button>
  </div>
</template>

<style scoped lang="scss">
.pick {
  display: inline-flex;
  flex: none;
  padding: 2px;
  background: var(--rail);
  border-radius: 5px;
}

button {
  padding: 3px 12px;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 22px;
  white-space: nowrap;
  background: none;
  border: 0;
  border-radius: 3px;
  cursor: pointer;

  &:hover {
    color: var(--ink);
  }

  &[aria-pressed='true'] {
    color: var(--brand);
    font-weight: 600;
    background: var(--surface);
  }

  span {
    margin-left: 5px;
    font-weight: 400;
    opacity: 0.8;
  }
}
</style>
