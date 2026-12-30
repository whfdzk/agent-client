<script setup lang="ts">
export interface Figure {
  label: string
  value: string
  /** 数字下面补一句，说明它怎么来的 */
  note?: string
  tone?: 'high' | 'mid'
  /** 最要紧的那个放大一号 */
  main?: boolean
}

// 一排数字，中间用细线隔开。没有做成一张张卡片：数字挨着放，一眼能从左扫到右
defineProps<{ figures: Figure[] }>()
</script>

<template>
  <dl class="strip">
    <div v-for="figure in figures" :key="figure.label" :class="[figure.tone, { main: figure.main }]">
      <dt>{{ figure.label }}</dt>
      <dd class="num">{{ figure.value }}</dd>
      <span v-if="figure.note">{{ figure.note }}</span>
    </div>
  </dl>
</template>

<style scoped lang="scss">
.strip {
  display: flex;
  flex-wrap: wrap;
  // 换行以后每行开头也会有一条竖线，往左挪 1 像素再裁掉
  overflow: hidden;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 4px;

  div {
    flex: 1 1 128px;
    margin-left: -1px;
    padding: 12px 18px 14px;
    border-left: 1px solid var(--line-soft);
  }

  .main {
    flex-basis: 190px;
  }
}

dt {
  color: var(--ink-2);
  font-size: 13px;
}

dd {
  font-weight: 600;
  font-size: 22px;
  line-height: 1.45;
  white-space: nowrap;

  .main & {
    color: var(--brand);
    font-size: 28px;
    line-height: 1.3;
  }

  .high & {
    color: var(--high);
  }

  .mid & {
    color: var(--mid);
  }
}

span {
  display: block;
  color: var(--ink-3);
  font-size: 12px;
}
</style>
