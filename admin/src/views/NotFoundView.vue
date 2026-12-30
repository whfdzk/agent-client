<script setup lang="ts">
import EmptyHint from '@/components/EmptyHint.vue'
</script>

<template>
  <EmptyHint title="没有这个页面" desc="地址可能写错了">
    <RouterLink to="/">回到首页</RouterLink>
  </EmptyHint>
</template>
