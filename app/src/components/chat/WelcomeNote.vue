<script setup>
/** 一进来看到的：店里的货架、小满的自我介绍、几个常见问题 */
import { ask } from '../../store/chat'
import { config } from '../../store/config'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import Shelf from '../brand/Shelf.vue'
import XiaoMan from '../brand/XiaoMan.vue'

defineProps({ questions: Boolean }) // 已经问过了就只留介绍，不再摆问题
</script>

<template>
  <div class="welcome">
    <Shelf :size="52" class="shelf" />
    <div class="hello">
      <XiaoMan :size="60" />
      <div>
        <h1>我是{{ config.botName }}，{{ config.shopName }}的 AI 客服</h1>
        <p>怎么用、坏了怎么办、订单到哪了、能不能退，都可以问。答的话出自哪里会写在下面，点开就能看原文。我办不了的，转给真人。</p>
      </div>
    </div>

    <template v-if="questions && config.quickQuestions.length">
      <div class="label">大家常问的</div>
      <div class="asks">
        <Tap v-for="q in config.quickQuestions" :key="q" class="ask" @click="ask(q)">
          <span>{{ q }}</span><SvgIcon name="right" :size="16" />
        </Tap>
      </div>
    </template>
  </div>
</template>

<style lang="scss" scoped>
.welcome {
  padding-top: 18px;

  @media (min-width: $wide) {
    padding-top: 36px;
  }
}

.shelf {
  max-width: 400px;
}

.hello {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  margin-top: 22px;
}

h1 {
  font-size: 20px;
  font-weight: 700;
  line-height: 1.4;

  @media (min-width: $wide) {
    font-size: 24px;
  }
}

p {
  margin-top: 6px;
  color: $ink-2;
}

.label {
  margin: 26px 0 8px;
  color: $ink-2;
  font-size: 14px;
}

.asks {
  display: grid;
  gap: 8px;

  @media (min-width: $wide) {
    grid-template-columns: 1fr 1fr;
  }
}

.ask {
  justify-content: space-between;
  gap: 8px;
  min-height: 46px;
  padding: 8px 14px;
  border: 1px solid #dccbb4;
  border-radius: $radius;
  background: $paper;
  text-align: left;

  .icon {
    color: $primary;
  }

  &:hover {
    border-color: $primary;
    background: $primary-faint;
  }
}
</style>
