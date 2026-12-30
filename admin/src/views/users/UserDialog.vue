<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { ref, watch } from 'vue'
import { adminApi } from '@/api/admin'
import { useAction } from '@/composables/useAction'

// 新建客服账号
const opened = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const empty = () => ({ username: '', password: '', nickname: '' })
const form = ref(empty())
const formRef = ref<FormInstance>()
// 和后端的要求一样。后端还会再查一遍，这里先拦一道，是为了让人少等一次
const rules: FormRules = {
  username: [{ required: true, pattern: /^\w{3,20}$/, message: '3 到 20 位，只能用字母、数字和下划线', trigger: 'blur' }],
  password: [{ required: true, min: 6, max: 32, message: '6 到 32 位', trigger: 'blur' }],
  nickname: [{ required: true, whitespace: true, max: 12, message: '1 到 12 个字', trigger: 'blur' }],
}

watch(opened, (open) => {
  if (!open) return
  form.value = empty()
  formRef.value?.clearValidate()
})

const { busyKey, act } = useAction()

async function save() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  if (!(await act('save', () => adminApi.addAgent(form.value), '建好了，把登录名和密码告诉他'))) return
  opened.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="opened" title="新建客服" width="420px" :close-on-click-modal="false">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk @submit.prevent="save">
      <el-form-item label="称呼，顾客看得到" prop="nickname">
        <el-input v-model="form.nickname" maxlength="12" />
      </el-form-item>
      <el-form-item label="登录名" prop="username">
        <el-input v-model.trim="form.username" maxlength="20" autocomplete="off" />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input v-model="form.password" type="password" show-password maxlength="32" autocomplete="new-password" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="opened = false">先不</el-button>
      <el-button type="primary" :loading="busyKey === 'save'" @click="save">建好</el-button>
    </template>
  </el-dialog>
</template>
