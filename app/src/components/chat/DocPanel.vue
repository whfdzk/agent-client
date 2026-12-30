<script setup>
/**
 * 看出处的原文。宽屏从右边滑出来，聊天还能接着用；窄屏从底部拉起来。
 * 打开就滚到小满引用的那一节，那几句话标成黄色，顾客自己一对就知道它有没有乱说。
 *
 * cite：{ messageId, n, list }，list 是这条回答的全部出处，n 是要看第几个。null 就是关着
 */
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { api } from '../../api'
import { findSection, markSentences, splitSections } from '../../utils/doc'
import { fullTime } from '../../utils/format'
import StateTip from '../base/StateTip.vue'
import SvgIcon from '../base/SvgIcon.vue'
import Tap from '../base/Tap'

const props = defineProps({ cite: { type: Object, default: null } })
const emit = defineEmits(['close', 'switch'])

const shown = ref(null) // 收起来的动画还没放完时，里面的字要还在
const one = computed(() => shown.value?.list.find((c) => c.n === shown.value.n))

const doc = ref(null)
const error = ref('')
const body = ref(null)

const sections = computed(() => splitSections(doc.value?.content))
const quoted = computed(() => (one.value ? findSection(sections.value, one.value) : -1))

watch(
  () => props.cite,
  async (cite) => {
    if (!cite) return
    shown.value = cite
    const { docId } = one.value
    const same = doc.value?.id === docId && !error.value
    if (!same) await load(docId)
    // 等的时候他可能又点了另一个出处，那就让后来的那次去滚
    if (props.cite !== cite) return
    await nextTick()
    showQuoted(same)
  },
)

async function load(docId) {
  doc.value = null
  error.value = ''
  try {
    const d = await api.doc(docId)
    if (one.value?.docId === docId) doc.value = d
  } catch (e) {
    if (one.value?.docId === docId) error.value = e.message
  }
}

function showQuoted(smooth) {
  const el = body.value
  const target = el?.querySelector('.quoted')
  // 上面留一点，看得到前一节的尾巴，知道自己在文章中间
  const top = target ? el.scrollTop + target.getBoundingClientRect().top - el.getBoundingClientRect().top - 44 : 0
  el?.scrollTo({ top, behavior: smooth ? 'smooth' : 'auto' })
}

const onKey = (e) => e.key === 'Escape' && props.cite && emit('close')
onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<template>
  <Transition name="slide">
    <div v-if="cite" class="layer" @click.self="$emit('close')">
      <div class="panel" role="dialog" aria-label="出处的原文">
        <div class="head">
          <span class="label">出处</span>
          <Tap v-for="c in shown.list" :key="c.n" class="pick num" :class="{ on: c.n === shown.n }" :aria-label="`第 ${c.n} 个：${c.title}`" @click="$emit('switch', c.n)">{{ c.n }}</Tap>
          <Tap class="icon-btn close" aria-label="关闭" @click="$emit('close')"><SvgIcon name="close" /></Tap>
        </div>

        <div ref="body" class="body">
          <div class="title">{{ doc?.title || one.title }}</div>
          <div v-if="doc" class="meta">{{ doc.category }}<template v-if="doc.productName">，{{ doc.productName }}</template>，{{ fullTime(doc.updatedAt) }} 更新</div>

          <template v-if="doc">
            <div v-if="quoted < 0 && one.snippet" class="section quoted">
              <span class="flag">文章后来改过，回答时看到的是这一段</span>
              <p class="said">{{ one.snippet }}</p>
            </div>
            <div v-for="(s, i) in sections" :key="i" class="section" :class="{ quoted: i === quoted }">
              <span v-if="i === quoted" class="flag">回答用的是这一段</span>
              <h3 v-if="s.title">{{ s.title }}</h3>
              <p v-for="(line, j) in s.lines" :key="j" class="said">
                <template v-if="i === quoted"><span v-for="(t, k) in markSentences(line, one.snippet)" :key="k" :class="{ hit: t.hit }">{{ t.text }}</span></template>
                <template v-else>{{ line }}</template>
              </p>
            </div>
          </template>

          <template v-else-if="error">
            <p class="gone">现在看不到全文：{{ error }}</p>
            <div v-if="one.snippet" class="section quoted">
              <span class="flag">回答时看到的是这一段</span>
              <p class="said">{{ one.snippet }}</p>
            </div>
          </template>
          <StateTip v-else loading text="正在取原文" />
        </div>
      </div>
    </div>
  </Transition>
</template>

<style lang="scss" scoped>
.layer {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: flex;
  align-items: flex-end;
  background: rgba(46, 33, 26, 0.45);
}

.panel {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 78%;
  border-radius: 10px 10px 0 0;
  background: $paper;
}

.slide-enter-active,
.slide-leave-active {
  transition: opacity 0.22s ease-out;

  .panel {
    transition: transform 0.22s ease-out;
  }
}

.slide-enter-from,
.slide-leave-to {
  opacity: 0;

  .panel {
    transform: translateY(100%);
  }
}

/* 宽屏：只占右边一条，不挡聊天，也就不要那层灰 */
@media (min-width: $wide) {
  .layer {
    position: absolute;
    inset: 0 0 0 auto;
    width: $panel;
    background: none;
  }

  .panel {
    box-sizing: border-box;
    height: 100%;
    border-left: 1px solid #d6c5ae;
    border-radius: 0;
  }

  .slide-enter-from,
  .slide-leave-to {
    .panel {
      transform: translateX(100%);
    }
  }
}

.head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 6px;
  height: 56px;
  padding: 0 8px 0 18px;
  border-bottom: 1px solid $line;
}

.label {
  margin-right: 4px;
  font-weight: 600;
}

.pick {
  min-width: 34px;
  height: 32px;
  border-radius: 4px;
  background: $primary-soft;
  color: $primary-dark;
  font-weight: 700;

  &.on {
    background: $primary;
    color: #fff;
  }
}

.close {
  margin-left: auto;
}

.body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 18px 18px 40px;
}

.title {
  font-size: 20px;
  font-weight: 700;
  line-height: 1.4;
}

.meta {
  margin-top: 4px;
  color: $ink-3;
  font-size: 13px;
}

.section {
  margin-top: 20px;
  line-height: 1.8;

  p + p,
  h3 + p {
    margin-top: 6px;
  }
}

h3 {
  font-size: 16px;
  font-weight: 700;
}

.quoted {
  position: relative;
  margin: 32px -6px 0;
  padding: 16px 14px 14px;
  border: 1px solid #dfb964;
  border-radius: 4px;
  background: #fffaec;
}

.flag {
  position: absolute;
  top: -12px;
  left: 10px;
  padding: 0 9px;
  border-radius: 3px;
  background: #7a4b05;
  color: #fff;
  font-size: 12px;
  line-height: 23px;
}

.hit {
  background: $mark;
  box-decoration-break: clone;
  -webkit-box-decoration-break: clone;
}

.gone {
  margin-top: 14px;
  color: $ink-2;
}
</style>
