<script setup>
/** 断线提示。连着的时候什么都不显示 */
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { conn } from '../../live/socket'
import SvgIcon from './SvgIcon.vue'

const down = computed(() => conn.status === 'offline' || conn.status === 'connecting')

// 网络抖一下，往往一秒内就自己好了。等一会儿还没好再告诉用户，免得闪来闪去
const shown = ref(false)
let timer = null
watch(
  down,
  (now) => {
    clearTimeout(timer)
    if (now) timer = setTimeout(() => (shown.value = true), 1500)
    else shown.value = false
  },
  { immediate: true },
)
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div v-if="shown" class="bar" role="status">
    <SvgIcon name="loading" class="spin" :size="15" />
    <span>{{ conn.status === 'connecting' ? '正在连接' : '网络断开了，正在重新连。连上以后，漏掉的话会自动补回来' }}</span>
  </div>
</template>

<style lang="scss" scoped>
.bar {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 7px 16px;
  background: $warn-soft;
  color: $warn;
  font-size: 13px;
  line-height: 18px;
}
</style>
