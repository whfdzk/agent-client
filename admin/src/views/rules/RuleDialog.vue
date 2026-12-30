<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { ref, watch } from 'vue'
import { adminApi } from '@/api/admin'
import type { Rule, RuleForm } from '@/api/types'
import { useAction } from '@/composables/useAction'
import { TICKET_CATEGORIES } from '@/utils/labels'

// 加一条规则，或者改一条。rule 是 null 就是新加
const props = defineProps<{ rule: Rule | null }>()
const opened = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const empty = (): RuleForm => ({ name: '', category: '安全', level: 'high', words: '', enabled: 1 })
const form = ref(empty())
const formRef = ref<FormInstance>()
const rules: FormRules = {
  name: [{ required: true, whitespace: true, message: '起个名字', trigger: 'blur' }],
  words: [{ required: true, whitespace: true, message: '至少写一个词', trigger: 'blur' }],
}

watch(opened, (open) => {
  if (!open) return
  const rule = props.rule
  form.value = rule
    ? { name: rule.name, category: rule.category, level: rule.level, words: rule.words, enabled: Number(rule.enabled) }
    : empty()
  formRef.value?.clearValidate()
})

const { busyKey, act } = useAction()

async function save() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  const task = () => (props.rule ? adminApi.updateRule(props.rule.id, form.value) : adminApi.addRule(form.value))
  if (!(await act('save', task, '保存了，马上生效'))) return
  opened.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="opened" :title="rule ? '改规则' : '加一条规则'" width="520px" :close-on-click-modal="false">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk @submit.prevent="save">
      <el-form-item label="名字，会写在工单的“为什么转人工”里" prop="name">
        <el-input v-model="form.name" maxlength="20" placeholder="例如 说到了起火冒烟" />
      </el-form-item>
      <el-form-item label="碰到了怎么办">
        <el-radio-group v-model="form.level" class="levels">
          <el-radio value="high">马上转人工，不让 AI 答</el-radio>
          <el-radio value="mid">AI 先答，再提醒可以转人工</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="工单归到哪一类">
        <el-select v-model="form.category">
          <el-option v-for="c in TICKET_CATEGORIES" :key="c" :label="c" :value="c" />
        </el-select>
      </el-form-item>
      <el-form-item label="说到哪些词算碰到" prop="words">
        <el-input v-model="form.words" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="漏电,起火,冒+烟" />
        <p class="tip">
          用逗号隔开，说到其中一个就算。用加号连着的要同时出现：“冒+烟”能认出“冒了好多烟”，只写“冒烟”就认不出。
        </p>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="opened = false">先不</el-button>
      <el-button type="primary" :loading="busyKey === 'save'" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
.levels {
  display: grid;
  justify-items: start;
}

.tip {
  margin-top: 6px;
  color: var(--ink-3);
  font-size: 13px;
  line-height: 1.7;
}
</style>
