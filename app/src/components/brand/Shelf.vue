<script setup>
/** 店里的一层货架，摆着几样小家电。放在欢迎语和登录页上，一看就知道这是家什么店 */
import ProductPic from './ProductPic.vue'

defineProps({
  size: { type: Number, default: 56 },
  dark: Boolean, // 放在深色底上
})

const GOODS = ['电水壶', '空气炸锅', '电饭煲', '破壁机', '风扇']
</script>

<template>
  <div class="shelf" :class="{ dark }" aria-hidden="true">
    <div class="goods"><ProductPic v-for="g in GOODS" :key="g" :name="g" :size="size" bare /></div>
    <div class="plank" />
  </div>
</template>

<style lang="scss" scoped>
.goods {
  display: flex;
  justify-content: space-around;
  margin-bottom: -6px; // 画的下边留了一点空，往下拉一拉，东西才是真的放在板子上
}

.plank {
  height: 7px;
  border-radius: 1px;
  background: #c9a17c;
}

.dark .plank {
  background: #e2b48a;
}
</style>
