<script setup lang="ts">
import { Bell, MuteNotification, SwitchButton } from '@element-plus/icons-vue'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppLogo from '@/components/AppLogo.vue'
import { useDeskAlerts } from '@/composables/useDeskAlerts'
import { liveStatus } from '@/live/client'
import { findNav, NAV } from '@/router/nav'
import { useAppStore } from '@/stores/app'
import { useDeskStore } from '@/stores/desk'
import { useSessionStore } from '@/stores/session'
import { useSoundStore } from '@/stores/sound'
import { ROLE_LABEL } from '@/utils/labels'

const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const app = useAppStore()
const desk = useDeskStore()
const sound = useSoundStore()

useDeskAlerts()
onMounted(app.load)

const items = computed(() => NAV.filter((item) => !item.admin || session.isAdmin))
const current = computed(() => findNav(route.path))
/** 工作台图标上的数字：没人接的工单，加上我这边没看的消息 */
const todo = computed(() => desk.waiting.length + desk.unreadTotal)

const leaving = ref(false)
async function logout() {
  leaving.value = true
  await session.logout()
  await router.push('/login')
}
</script>

<template>
  <div class="frame">
    <div class="rail">
      <RouterLink to="/" class="logo" aria-label="迅答，回到首页">
        <AppLogo :size="26" />
        <span>迅答</span>
      </RouterLink>

      <nav aria-label="主菜单">
        <RouterLink
          v-for="item in items"
          :key="item.label"
          :to="item.pages[0].path"
          class="item"
          :class="{ current: item === current }"
        >
          <el-icon :size="20"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
          <b v-if="item.pages[0].path === '/desk' && todo" class="num">{{ todo > 99 ? '99+' : todo }}</b>
        </RouterLink>
      </nav>

      <div class="foot">
        <el-tooltip
          v-if="app.demo"
          placement="right"
          content="后端没有配模型密钥，AI 说的话是本地按规则生成的"
        >
          <span class="demo" tabindex="0">演示模式</span>
        </el-tooltip>
        <el-tooltip placement="right" :content="sound.on ? '来新工单会响一下，点这里关掉' : '提示音关着，点这里打开'">
          <button type="button" :aria-pressed="sound.on" aria-label="提示音" @click="sound.toggle">
            <el-icon :size="17"><component :is="sound.on ? Bell : MuteNotification" /></el-icon>
          </button>
        </el-tooltip>
        <el-tooltip placement="right" content="退出登录">
          <button type="button" :disabled="leaving" aria-label="退出登录" @click="logout">
            <el-icon :size="17"><SwitchButton /></el-icon>
          </button>
        </el-tooltip>
        <div class="me">
          <strong class="ellipsis">{{ session.user?.nickname }}</strong>
          <span>{{ session.user && ROLE_LABEL[session.user.role] }}</span>
        </div>
      </div>
    </div>

    <main>
      <p v-if="liveStatus === 'offline'" class="offline" role="status">
        和服务器断开了，正在重新连。这会儿来的新工单和新消息会晚几秒才看到。
      </p>
      <div class="page"><RouterView /></div>
    </main>
  </div>
</template>

<style scoped lang="scss">
.frame {
  display: grid;
  grid-template-columns: 76px minmax(0, 1fr);
  height: 100%;
}

.rail {
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: var(--rail);
}

.logo {
  display: flex;
  flex: none;
  flex-direction: column;
  gap: 3px;
  align-items: center;
  padding: 14px 0 12px;
  color: var(--ink);
  font-weight: 600;
  font-size: 13px;
  line-height: 1.4;
  letter-spacing: 0.1em;
  text-decoration: none;
}

nav {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  scrollbar-width: none;
}

.item {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: center;
  // 屏幕矮的时候自动收一点，九个菜单也能放下
  padding: clamp(5px, 1vh, 10px) 0;
  color: var(--ink-2);
  font-size: 12px;
  line-height: 1.4;
  text-decoration: none;

  &:hover {
    color: var(--ink);
    background: rgb(255 255 255 / 45%);
  }

  // 选中的和右边页面用同一个底色，看着像从菜单条里翻出来的一页
  &.current {
    color: var(--brand);
    font-weight: 600;
    background: var(--bg);
    box-shadow: inset 3px 0 0 var(--brand);
  }

  b {
    position: absolute;
    top: 3px;
    left: 42px;
    min-width: 18px;
    padding: 0 5px;
    color: #fff;
    font-weight: 600;
    font-size: 11px;
    line-height: 17px;
    text-align: center;
    background: var(--high);
    border-radius: 9px;
  }
}

.foot {
  display: flex;
  flex: none;
  flex-wrap: wrap;
  justify-content: center;
  padding: 8px 6px 12px;

  button {
    display: grid;
    place-items: center;
    width: 30px;
    height: 30px;
    padding: 0;
    color: var(--ink-2);
    background: none;
    border: 0;
    border-radius: 4px;
    cursor: pointer;

    &:hover {
      color: var(--ink);
      background: rgb(255 255 255 / 60%);
    }
  }
}

.demo {
  margin-bottom: 6px;
  padding: 0 5px;
  color: var(--ai);
  font-size: 12px;
  line-height: 18px;
  background: var(--ai-wash);
  border: 1px solid var(--ai-line);
  border-radius: 3px;
}

.me {
  width: 100%;
  margin-top: 4px;
  color: var(--ink-3);
  font-size: 12px;
  line-height: 1.4;
  text-align: center;

  strong {
    display: block;
    color: var(--ink);
    font-weight: 500;
  }
}

main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}

.page {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.offline {
  flex: none;
  padding: 5px var(--page-side);
  color: var(--mid);
  font-size: 13px;
  background: var(--mid-wash);
  border-bottom: 1px solid var(--mid-line);
}
</style>
