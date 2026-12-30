<script setup lang="ts">
import type { DocStatus } from '@/api/types'
import ToneTag from '@/components/ToneTag.vue'
import { DOC_STATUS_LABEL } from '@/utils/labels'

defineProps<{ status: DocStatus }>()

const TONE = { draft: 'mid', published: 'ok', obsolete: 'plain', rejected: 'high' } as const
</script>

<template>
  <ToneTag :tone="TONE[status]">{{ DOC_STATUS_LABEL[status] }}</ToneTag>
</template>
