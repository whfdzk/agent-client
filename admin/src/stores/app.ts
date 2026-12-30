import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi } from '@/api/auth'
import type { ClientConfig, FeatureKey } from '@/api/types'

/** 全站共用的配置：店名、AI 叫什么、四个亮点现在跑第几版 */
export const useAppStore = defineStore('app', () => {
  const config = ref<ClientConfig>()

  const botName = computed(() => config.value?.botName || '小满')
  const shopName = computed(() => config.value?.shopName || '暖禾小家电')
  const demo = computed(() => config.value?.aiDemo ?? false)
  const version = (key: FeatureKey) => config.value?.versions[key] ?? 3

  async function load() {
    // 取不到也能用上面的默认值，不打断人
    config.value = await authApi.clientConfig().catch(() => config.value)
  }

  return { botName, shopName, demo, version, load }
})
