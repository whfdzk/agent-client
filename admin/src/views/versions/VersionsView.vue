<script setup lang="ts">
import { Check } from '@element-plus/icons-vue'
import { onMounted } from 'vue'
import { adminApi } from '@/api/admin'
import type { FeatureKey, FeatureVersion } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import PageFrame from '@/components/PageFrame.vue'
import { useAction } from '@/composables/useAction'
import { useRequest } from '@/composables/useRequest'
import { useAppStore } from '@/stores/app'
import { askConfirm } from '@/utils/confirm'

const app = useAppStore()
const { data, error, loading, run } = useRequest(adminApi.versions)
onMounted(() => run())

/** 切换以后去哪能看出差别，讲课时照着做 */
const HOW_TO_SEE: Record<FeatureKey, { text: string; to: string; link: string }> = {
  handoff: { text: '用顾客账号说“炸锅冒烟了”，看 AI 答不答，工单带没带前情。', to: '/quality/eval', link: '跑评测' },
  kb: { text: '同一句话三版各搜一遍，看搜到的有什么不同。', to: '/knowledge/try', link: '试搜一下' },
  learn: { text: '结一张工单，勾上“教给 AI”，看知识库里多了什么。', to: '/knowledge', link: '看知识库' },
  cost: { text: '用一个顾客账号连着问，看几次以后会怎样。', to: '/cost', link: '看费用' },
}

const { busyKey, act } = useAction()

async function change(feature: FeatureVersion, version: number) {
  const target = feature.options.find((o) => o.version === version)
  const sure = await askConfirm({
    title: `“${feature.name}”换成第 ${version} 版？`,
    message: `${target?.title ?? ''}。马上生效，正在咨询的顾客也会受影响。后端重启以后，回到配置文件里写的那一版。`,
    confirmText: `换成第 ${version} 版`,
  })
  if (!sure) return
  const task = () => adminApi.setVersion(feature.key, version)
  if (await act(`${feature.key}-${version}`, task, `“${feature.name}”现在跑第 ${version} 版`)) {
    void run({ silent: true })
    void app.load() // 别的页面也要知道现在是第几版
  }
}
</script>

<template>
  <PageFrame desc="同一件事做了三版，在这里当场切换，对比差在哪">
    <ErrorNotice v-if="error" :message="error" @retry="run()" />
    <div v-if="!data && loading" v-loading="true" class="first-load" />
    <EmptyHint v-else-if="data && !data.length" title="后端没有返回任何方案" />

    <!-- 一行一件事，一列一版，横着看就是从第 1 版怎么改到第 3 版 -->
    <section v-for="feature in data" :key="feature.key" class="row">
      <header>
        <h2>{{ feature.name }}</h2>
        <p v-if="HOW_TO_SEE[feature.key]">
          {{ HOW_TO_SEE[feature.key].text }}
          <RouterLink :to="HOW_TO_SEE[feature.key].to">{{ HOW_TO_SEE[feature.key].link }}</RouterLink>
        </p>
      </header>
      <article
        v-for="option in feature.options"
        :key="option.version"
        :class="{ on: option.version === feature.current }"
        :aria-current="option.version === feature.current || undefined"
      >
        <div class="which">
          <b class="num">{{ option.version }}</b>
          <h3>{{ option.title }}</h3>
        </div>
        <p>{{ option.desc }}</p>
        <strong v-if="option.version === feature.current"><el-icon><Check /></el-icon>正在用这一版</strong>
        <el-button v-else :loading="busyKey === `${feature.key}-${option.version}`" @click="change(feature, option.version)">
          换成这一版
        </el-button>
      </article>
    </section>
  </PageFrame>
</template>

<style scoped lang="scss">
.first-load {
  height: 360px;
}

.row {
  display: grid;
  grid-template-columns: minmax(180px, 0.8fr) repeat(3, minmax(0, 1fr));
  margin-bottom: 16px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 4px;
}

header,
article {
  padding: 16px 18px;
}

header {
  p {
    margin-top: 6px;
    color: var(--ink-3);
    font-size: 13px;
  }
}

article {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  border-left: 1px solid var(--line-soft);

  p {
    margin: 6px 0 14px;
    color: var(--ink-2);
    font-size: 13px;
  }

  .el-button,
  strong {
    margin-top: auto;
  }
}

.which {
  display: flex;
  gap: 10px;
  align-items: baseline;

  b {
    color: var(--line-strong);
    font-weight: 600;
    font-size: 24px;
    line-height: 1;
  }
}

// 正在用的整格填成靛蓝，站在教室后排也看得出是哪一版
.on {
  color: #fff;
  background: var(--brand);

  p,
  .which b {
    color: #dfe6f8;
  }

  strong {
    display: flex;
    gap: 6px;
    align-items: center;
    min-height: 32px;
    font-weight: 600;
  }
}
</style>
