<script setup>
/** 我的 */
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import Avatar from '../../components/base/Avatar.vue'
import SvgIcon from '../../components/base/SvgIcon.vue'
import Tap from '../../components/base/Tap'
import Shelf from '../../components/brand/Shelf.vue'
import PageFrame from '../../components/shell/PageFrame.vue'
import { logout } from '../../store/app'
import { config } from '../../store/config'
import { session } from '../../store/session'
import { confirm } from '../../utils/feedback'
import { goLogin, goTab, openHistory, openOrders } from '../../utils/nav'

onLoad(() => session.token || goLogin())

const LINKS = [
  { text: '我的订单', note: '看物流，带着订单去问', icon: 'order', go: openOrders },
  { text: '以前的咨询', note: '翻出聊过的内容', icon: 'history', go: openHistory },
  { text: '我的工单', note: '转给客服的事，处理到哪了', icon: 'ticket', go: () => goTab('tickets') },
]

const leaving = ref(false)
async function out() {
  if (!(await confirm('退出登录？聊天记录和工单都留着，下次登录还在。', '退出'))) return
  leaving.value = true
  await logout()
}
</script>

<template>
  <PageFrame v-if="session.user" title="我的" tab="me">
    <div class="who">
      <Avatar :name="session.user.nickname" :size="60" />
      <div class="names">
        <div class="nick ellipsis">{{ session.user.nickname }}</div>
        <div class="user ellipsis">登录名 {{ session.user.username }}</div>
      </div>
    </div>

    <div class="card links">
      <Tap v-for="l in LINKS" :key="l.text" class="to" @click="l.go()">
        <SvgIcon :name="l.icon" :size="23" class="pic" />
        <span class="text">{{ l.text }}<i>{{ l.note }}</i></span>
        <SvgIcon name="right" :size="17" class="arrow" />
      </Tap>
    </div>

    <Tap class="btn block" :disabled="leaving" @click="out"><SvgIcon name="logout" :size="18" />退出登录</Tap>

    <div class="shop">
      <Shelf :size="46" />
      <p>{{ config.shopName }}</p>
    </div>
  </PageFrame>
</template>

<style lang="scss" scoped>
.who {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 4px 22px;
}

.names {
  min-width: 0;
}

.nick {
  font-size: 21px;
  font-weight: 700;
  line-height: 1.4;
}

.user {
  color: $ink-2;
  font-size: 14px;
}

.links {
  overflow: hidden;
  margin-bottom: 16px;
}

.to {
  gap: 14px;
  box-sizing: border-box;
  width: 100%;
  min-height: 66px;
  padding: 10px 16px;
  text-align: left;

  &:not(:last-child) {
    border-bottom: 1px solid $line;
  }

  &:hover {
    background: $hover;
  }
}

.pic {
  color: $primary;
}

.text {
  flex: 1;
  font-size: 16px;
  line-height: 1.45;

  i {
    display: block;
    color: $ink-2;
    font-size: 13px;
    font-style: normal;
  }
}

.arrow {
  color: $ink-3;
}

.shop {
  max-width: 300px;
  margin: 52px auto 0;
  color: $ink-3;
  font-size: 13px;
  text-align: center;

  p {
    margin-top: 10px;
  }
}
</style>
