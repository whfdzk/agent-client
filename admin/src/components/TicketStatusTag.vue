<script setup lang="ts">
import type { TicketStatus } from '@/api/types'
import { TICKET_STATUS_LABEL } from '@/utils/labels'
import ToneTag from './ToneTag.vue'

defineProps<{ status: TicketStatus }>()

const TONE = { open: 'mid', doing: 'brand', done: 'ok' } as const
</script>

<template>
  <ToneTag :tone="TONE[status]">{{ TICKET_STATUS_LABEL[status] }}</ToneTag>
</template>
