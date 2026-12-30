import { defineStore } from 'pinia'
import { ref } from 'vue'
import { readSound, readUser, saveSound } from '@/utils/storage'
import { playDing } from '@/utils/sound'

export const useSoundStore = defineStore('sound', () => {
  // 没设过的话，客服默认开；管理员不接单，默认关
  const on = ref(readSound() ?? readUser()?.role === 'agent')

  function toggle() {
    on.value = !on.value
    saveSound(on.value)
    if (on.value) void playDing() // 打开时响一下，让人知道是什么声音
  }

  function ding(urgent = false) {
    if (on.value) void playDing(urgent)
  }

  return { on, toggle, ding }
})
