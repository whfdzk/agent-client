<script setup lang="ts">
import { computed, onMounted, reactive } from 'vue'
import { adminApi } from '@/api/admin'
import type { Setting } from '@/api/types'
import { useAction } from '@/composables/useAction'
import { useRequest } from '@/composables/useRequest'
import EmptyHint from './EmptyHint.vue'
import ErrorNotice from './ErrorNotice.vue'

// 几个能在页面上改的数。费用页和转人工页各显示和自己有关的几个
const props = defineProps<{ show: (setting: Setting) => boolean }>()

const { data, error, loading, run } = useRequest(adminApi.settings)
onMounted(() => run())

const settings = computed(() => data.value?.filter(props.show) ?? [])

// 正在改还没保存的，只记改过的那几个
const edited = reactive<Record<string, string>>({})
const changed = (s: Setting) => edited[s.name] !== undefined && edited[s.name].trim() !== s.value

const { busyKey, act } = useAction()

async function save(setting: Setting) {
  const value = edited[setting.name].trim()
  const saved = await act(setting.name, () => adminApi.saveSetting(setting.name, value), '改好了，马上生效')
  if (!saved) return
  delete edited[setting.name]
  void run({ silent: true })
}
</script>

<template>
  <ErrorNotice v-if="error" :message="error" @retry="run()" />
  <EmptyHint v-else-if="data && !settings.length" title="没有能改的设置" />
  <ul v-loading="loading && !data">
    <li v-for="setting in settings" :key="setting.name">
      <label :for="`setting-${setting.name}`">{{ setting.note || setting.name }}</label>
      <form @submit.prevent="save(setting)">
        <el-input
          :id="`setting-${setting.name}`"
          :model-value="edited[setting.name] ?? setting.value"
          class="num"
          @update:model-value="edited[setting.name] = $event"
        />
        <el-button
          type="primary"
          native-type="submit"
          :disabled="!changed(setting) || !edited[setting.name].trim()"
          :loading="busyKey === setting.name"
        >
          保存
        </el-button>
      </form>
    </li>
  </ul>
</template>

<style scoped lang="scss">
ul {
  min-height: 40px;
}

li {
  display: flex;
  gap: 8px 20px;
  align-items: center;
  justify-content: space-between;
  padding: 9px 0;
  border-top: 1px solid var(--line-soft);

  &:first-child {
    border-top: 0;
  }
}

label {
  color: var(--ink-2);
  font-size: 13px;
}

form {
  display: flex;
  flex: none;
  gap: 8px;
}

.el-input {
  width: 116px;
}
</style>
