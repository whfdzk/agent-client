<script setup>
/** 谁在说话：头像加名字。小满是麦粒，人工客服是蓝色的字头像加“人工客服”四个字，一眼就能分开 */
import { config } from '../../store/config'
import Avatar from '../base/Avatar.vue'
import XiaoMan from '../brand/XiaoMan.vue'

defineProps({
  agent: Boolean,
  name: { type: String, default: '' },
  busy: Boolean,
})
</script>

<template>
  <div class="speaker">
    <Avatar v-if="agent" :name="name" :size="30" agent />
    <XiaoMan v-else :size="32" :busy="busy" />
    <b>{{ name || (agent ? '客服' : config.botName) }}</b>
    <span class="tag" :class="{ agent }">{{ agent ? '人工客服' : 'AI 客服' }}</span>
  </div>
</template>

<style lang="scss" scoped>
.speaker {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 7px;
  font-size: 14px;
}
</style>
