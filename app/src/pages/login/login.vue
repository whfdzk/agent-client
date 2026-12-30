<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import Tap from '../../components/base/Tap'
import Logo from '../../components/brand/Logo.vue'
import Shelf from '../../components/brand/Shelf.vue'
import XiaoMan from '../../components/brand/XiaoMan.vue'
import { startApp } from '../../store/app'
import { config } from '../../store/config'
import { login, register, session } from '../../store/session'
import { goChat } from '../../utils/nav'
import { tabName } from '../../utils/storage'

const TEST_ACCOUNTS = ['abei', 'xiaoyu']
const TEST_PASSWORD = '123456'

const isNew = ref(false) // 登录还是注册
const busy = ref(false)
const error = ref('')
const form = reactive({ username: '', password: '', nickname: '' })

onLoad(() => {
  if (session.token) return goChat()
  error.value = session.notice
  // 地址里写了 ?u=abei，多半就是想登录这个人
  if (TEST_ACCOUNTS.includes(tabName)) fill(tabName)
})

function fill(username) {
  isNew.value = false
  Object.assign(form, { username, password: TEST_PASSWORD })
}

function switchMode() {
  isNew.value = !isNew.value
  error.value = ''
}

/** 填得不对就返回一句提示 */
function check() {
  if (!form.username.trim()) return '请填登录名'
  if (isNew.value && !form.nickname.trim()) return '请填昵称，客服会这样称呼你'
  if (!form.password) return '请填密码'
  if (isNew.value && form.password.length < 6) return '密码至少 6 位'
  return ''
}

async function submit() {
  if (busy.value) return
  error.value = check()
  if (error.value) return
  busy.value = true
  try {
    const account = { username: form.username.trim(), password: form.password }
    if (isNew.value) await register({ ...account, nickname: form.nickname.trim() })
    else await login(account)
    startApp()
    goChat()
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="login">
    <div class="side">
      <div class="brand"><Logo :size="42" light /><b>迅答</b></div>
      <div class="talk">
        <p class="slogan">按一下铃，<br />就有人应。</p>
        <p class="about">{{ config.shopName }}的客服。{{ config.botName }}先答，答案出自哪里都写给你看；它办不了的，真人接着办。</p>
      </div>
      <div class="counter"><XiaoMan :size="76" /><Shelf :size="68" dark class="shelf" /></div>
    </div>

    <div class="main">
      <div class="form">
        <h1>{{ isNew ? '注册' : '登录' }}</h1>

        <div class="label">登录名</div>
        <input v-model="form.username" class="field" maxlength="32" placeholder="字母和数字" placeholder-class="input-hint" @confirm="submit" />
        <template v-if="isNew">
          <div class="label">昵称</div>
          <input v-model="form.nickname" class="field" maxlength="20" placeholder="客服怎么称呼你" placeholder-class="input-hint" @confirm="submit" />
        </template>
        <div class="label">密码</div>
        <input v-model="form.password" class="field" type="password" maxlength="64" placeholder="至少 6 位" placeholder-class="input-hint" @confirm="submit" />

        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <Tap class="btn primary block submit" :disabled="busy" @click="submit">
          {{ busy ? '请稍等' : isNew ? '注册并登录' : '登录' }}
        </Tap>
        <Tap class="link switch" @click="switchMode">{{ isNew ? '已经有账号了，去登录' : '还没有账号，注册一个' }}</Tap>

        <div v-if="!isNew" class="test">
          <span>测试账号，点一下就填好：</span>
          <Tap v-for="name in TEST_ACCOUNTS" :key="name" class="btn small" @click="fill(name)">{{ name }}</Tap>
        </div>
        <p v-if="tabName" class="tab-tip">这个标签页单独登录（{{ tabName }}），不影响别的标签页</p>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.login {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  min-height: 100dvh;
  background: $bg;

  @media (min-width: $wide) {
    flex-direction: row;
  }
}

/* 陶土色的一面墙，墙上一层货架。窄屏在上面，宽屏在左边 */
.side {
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  padding: 26px 24px 0;
  background: $primary-dark;
  color: #fff;

  @media (min-width: $wide) {
    width: 46%;
    padding: 44px 56px;
  }
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 25px;
  letter-spacing: 5px;
}

.talk {
  display: none;

  @media (min-width: $wide) {
    display: block;
    margin: auto 0;
  }
}

.slogan {
  font-size: clamp(38px, 4vw, 56px);
  font-weight: 700;
  line-height: 1.35;
}

.about {
  max-width: 24em;
  margin-top: 18px;
  color: #f8dfcf;
  font-size: 16px;
  line-height: 1.8;
}

.counter {
  display: flex;
  align-items: flex-end;
  gap: 14px;
  max-width: 480px;
  margin-top: 22px;
  padding-bottom: 16px;

  .shelf {
    flex: 1;
    min-width: 0;
  }

  @media (min-width: $wide) {
    margin-top: 0;
    padding-bottom: 0;
  }
}

.main {
  flex: 1;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: 28px 24px 40px;

  @media (min-width: $wide) {
    align-items: center;
  }
}

.form {
  width: 100%;
  max-width: 350px;
}

h1 {
  margin-bottom: 8px;
  font-size: 26px;
  font-weight: 700;
}

.label {
  margin: 14px 0 6px;
  color: $ink-2;
  font-size: 14px;
}

.error {
  margin-top: 14px;
  padding: 8px 12px;
  border-radius: 4px;
  background: $danger-soft;
  color: $danger;
}

.submit {
  height: 46px;
  margin-top: 20px;
  font-size: 16px;
}

.switch {
  width: 100%;
  min-height: 46px;
}

.test {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid $line;
  color: $ink-2;
  font-size: 14px;

  span {
    width: 100%;
  }
}

.tab-tip {
  margin-top: 16px;
  color: $ink-2;
  font-size: 13px;
}
</style>
