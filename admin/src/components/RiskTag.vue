<script setup lang="ts">
import type { Risk } from '@/api/types'
import { RISK_LABEL } from '@/utils/labels'
import ToneTag from './ToneTag.vue'

defineProps<{ risk: Risk }>()
</script>

<template>
  <ToneTag :tone="risk === 'low' ? 'plain' : risk" :solid="risk === 'high'">{{ RISK_LABEL[risk] }}</ToneTag>
</template>
