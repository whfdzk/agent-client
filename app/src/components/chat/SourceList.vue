<script setup>
/** 回答下面的出处清单。点一行，看那篇文章的原文 */
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'

defineProps({
  cites: { type: Array, required: true },
  now: { type: Number, default: 0 },
})
defineEmits(['open'])
</script>

<template>
  <div class="sources">
    <div class="label"><SvgIcon name="book" :size="16" />上面的话出自这里，点开看原文</div>
    <Tap v-for="c in cites" :key="c.n" class="source" :class="{ on: c.n === now }" @click="$emit('open', c.n)">
      <span class="n num">{{ c.n }}</span>
      <span class="ellipsis">{{ c.title }}<template v-if="c.section">，{{ c.section }}</template></span>
      <SvgIcon name="right" :size="15" />
    </Tap>
  </div>
</template>

<style lang="scss" scoped>
.sources {
  margin-top: 14px;
  padding-top: 10px;
  border-top: 1px dashed #d6c5ae;
}

.label {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
  color: $ink-2;
  font-size: 13px;
}

.source {
  gap: 8px;
  box-sizing: border-box;
  width: 100%;
  min-height: 38px;
  padding: 0 6px;
  border-radius: 4px;
  font-size: 14px;
  text-align: left;

  .ellipsis {
    flex: 1;
  }

  .icon {
    color: $ink-3;
  }

  &:hover,
  &.on {
    background: $primary-faint;
  }
}

.n {
  flex: none;
  min-width: 18px;
  border-radius: 3px;
  background: $primary-soft;
  color: $primary-dark;
  font-size: 12px;
  font-weight: 700;
  line-height: 18px;
  text-align: center;
}

.on .n {
  background: $primary;
  color: #fff;
}
</style>
