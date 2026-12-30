<script setup>
/** 除了聊天页，别的页面都长这样：上面标题，下面一列内容，内容自己滚 */
import { goBack } from '../../utils/nav'
import ConnBar from '../base/ConnBar.vue'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'
import Shell from './Shell.vue'

defineProps({
  title: { type: String, required: true },
  tab: { type: String, required: true },
  // 窄屏要不要返回键。给的是“前面没有页面时回哪个标签”，不给就没有返回键
  back: { type: String, default: '' },
  // 宽屏一般靠左边的导航走，只有从列表点进去的详情页才要返回键
  deep: Boolean,
})
</script>

<template>
  <Shell :tab="tab" :bar="!back">
    <div class="head" :class="{ deep }">
      <Tap v-if="back" class="icon-btn back" aria-label="返回" @click="goBack(back)"><SvgIcon name="back" :size="24" /></Tap>
      <h1>{{ title }}</h1>
    </div>
    <ConnBar />
    <div class="scroll"><div class="column"><slot /></div></div>
  </Shell>
</template>

<style lang="scss" scoped>
.head {
  flex: none;
  display: flex;
  align-items: center;
  box-sizing: border-box;
  height: 56px;
  padding: 0 8px;

  @media (min-width: $wide) {
    width: 100%;
    max-width: calc(#{$column} + 48px);
    height: 84px;
    margin: 0 auto;
    padding: 24px 24px 0;

    &:not(.deep) .back {
      display: none;
    }

    &.deep {
      padding-left: 12px;
    }
  }
}

h1 {
  margin: 0 8px;
  font-size: 19px;
  font-weight: 700;
  line-height: 1.3;

  @media (min-width: $wide) {
    margin-left: 0;
    font-size: 24px;
  }
}

.scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.column {
  box-sizing: border-box;
  max-width: calc(#{$column} + 48px);
  margin: 0 auto;
  padding: 4px 14px 32px;

  @media (min-width: $wide) {
    padding: 12px 24px 48px;
  }
}
</style>
