<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppLogo from '@/components/AppLogo.vue'
import { errorText } from '@/composables/useRequest'
import { useSessionStore } from '@/stores/session'

const route = useRoute()
const router = useRouter()
const session = useSessionStore()

const formRef = ref<FormInstance>()
const form = reactive({ username: '', password: '' })
const rules: FormRules = {
  username: [{ required: true, message: '填登录名', trigger: 'blur' }],
  password: [{ required: true, message: '填密码', trigger: 'blur' }],
}

const loading = ref(false)
const error = ref('')

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || loading.value) return
  loading.value = true
  error.value = ''
  try {
    // 顾客账号登进来时，login 里会退掉它并抛出“请换客服或管理员账号”
    await session.login(form.username, form.password)
    // 登录过期前在看哪个页面，登录完接着看。next 只认站内地址，免得被人拿来跳去别的网站
    const next = route.query.next
    await router.replace(typeof next === 'string' && /^\/(?!\/)/.test(next) ? next : '/')
  } catch (e) {
    error.value = errorText(e)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <div class="words" aria-hidden="true">
      <p class="ask">有人问，</p>
      <p class="answer">就有人应。</p>
    </div>

    <main>
      <div class="brand">
        <AppLogo :size="34" />
        <h1>迅答</h1>
        <span>暖禾小家电</span>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        hide-required-asterisk
        @submit.prevent="submit"
      >
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <el-form-item label="登录名" prop="username">
          <el-input v-model.trim="form.username" name="username" autocomplete="username" autofocus />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            name="password"
            type="password"
            show-password
            autocomplete="current-password"
          />
        </el-form-item>
        <el-button type="primary" native-type="submit" class="submit" :loading="loading">登录</el-button>
        <p class="note">客服进工作台，管理员进后台，都从这里登录。</p>
      </el-form>
    </main>
  </div>
</template>

<style scoped lang="scss">
.login {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 440px;
  height: 100%;
  min-height: 520px;
  background: var(--rail);
}

// 两句话各占一个角，用标志里的直角引号框着：问的在左上，应的在右下
.words {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: clamp(36px, 6vw, 88px);
  color: var(--ink);
  font-weight: 600;
  font-size: clamp(36px, 4.2vw, 64px);
  line-height: 1.3;
}

.ask,
.answer {
  padding: 0.55em 0.7em;
}

.ask {
  align-self: flex-start;
  border: solid #8a9fd6;
  border-width: 14px 0 0 14px;
}

.answer {
  align-self: flex-end;
  color: var(--brand);
  border: solid var(--brand);
  border-width: 0 14px 14px 0;
}

main {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 0 56px;
  background: var(--surface);
}

.brand {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 32px;

  h1 {
    font-weight: 600;
    font-size: 24px;
    letter-spacing: 0.08em;
  }

  span {
    padding-left: 12px;
    color: var(--ink-3);
    border-left: 1px solid var(--line);
  }
}

.error {
  margin-bottom: 16px;
  padding: 8px 12px;
  color: var(--high);
  background: var(--high-wash);
  border: 1px solid var(--high-line);
  border-radius: 4px;
}

.submit {
  width: 100%;
  margin-top: 4px;
}

.note {
  margin-top: 14px;
  color: var(--ink-3);
  font-size: 13px;
}
</style>
