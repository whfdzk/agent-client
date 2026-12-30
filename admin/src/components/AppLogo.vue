<script setup lang="ts">
// 标志：一对直角引号。左上那个是有人问，右下那个是有人应
defineProps<{ size: number }>()
</script>

<template>
  <svg :width="size" :height="size" viewBox="0 0 32 32" fill="none" stroke-width="4.5" aria-hidden="true">
    <path d="M5 20V5h14" stroke="var(--logo-ask, #8a9fd6)" />
    <path d="M27 12v15H13" stroke="var(--logo-answer, #2f4b9c)" />
  </svg>
</template>
