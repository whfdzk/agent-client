<script setup lang="ts">
import type { Ticket } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import RiskTag from '@/components/RiskTag.vue'
import { useNow } from '@/composables/useNow'
import { useDeskStore } from '@/stores/desk'
import { formatDuration } from '@/utils/format'
import DueText from './DueText.vue'

// 左栏：上面是没人接的，下面是我接了还没结的
defineProps<{ current: number | null; takingId: number | null }>()
defineEmits<{ select: [ticketId: number]; take: [ticket: Ticket] }>()

const desk = useDeskStore()
const now = useNow()
</script>

<template>
  <section class="queue">
    <ErrorNotice v-if="desk.error" class="error" :message="desk.error" @retry="desk.refresh" />

    <div class="scroll">
      <h2>等人接 <span class="num">{{ desk.waiting.length }}</span></h2>
      <ul>
        <li v-for="ticket in desk.waiting" :key="ticket.id" :class="[ticket.risk, { current: ticket.id === current }]">
          <button type="button" class="open" @click="$emit('select', ticket.id)">
            <span class="line">
              <RiskTag v-if="ticket.risk !== 'low'" :risk="ticket.risk" />
              <strong class="ellipsis">{{ ticket.title }}</strong>
            </span>
            <span class="line sub">
              <span class="ellipsis">{{ ticket.customerName }} · {{ ticket.category }}</span>
              <span v-if="ticket.reason" class="ellipsis reason" :title="ticket.reason">{{ ticket.reason }}</span>
            </span>
            <span class="line sub times">
              <span class="num">等了 {{ formatDuration(now - ticket.createdAt) }}</span>
              <DueText :due-at="ticket.dueAt" :now="now" />
            </span>
          </button>
          <el-button
            class="take"
            size="small"
            :type="ticket.risk === 'high' ? 'danger' : 'primary'"
            :loading="takingId === ticket.id"
            @click="$emit('take', ticket)"
          >
            接单
          </el-button>
        </li>
      </ul>
      <EmptyHint v-if="desk.loaded && !desk.waiting.length" title="没有人在等" desc="来了新工单会在这里出现，标题也会闪" />

      <h2>我在处理 <span class="num">{{ desk.mine.length }}</span></h2>
      <ul>
        <li v-for="{ ticket, conv } in desk.mine" :key="ticket.id" :class="{ current: ticket.id === current }">
          <button type="button" class="open" @click="$emit('select', ticket.id)">
            <span class="line">
              <RiskTag v-if="ticket.risk === 'high'" risk="high" />
              <strong class="ellipsis">{{ ticket.customerName }}</strong>
              <b v-if="conv && desk.unread[conv.id]" class="unread num">{{ desk.unread[conv.id] }}</b>
            </span>
            <span class="sub ellipsis">{{ conv?.lastText || ticket.title }}</span>
            <DueText class="sub" :due-at="ticket.dueAt" :now="now" />
          </button>
        </li>
      </ul>
      <p v-if="desk.loaded && !desk.mine.length" class="none">手上没有工单，从上面接一张</p>
    </div>

    <footer>
      今天结了 <b class="num">{{ desk.doneToday }}</b> 单<template v-if="desk.avgMinutes">
        ，平均 <b class="num">{{ Math.max(1, Math.round(desk.avgMinutes)) }}</b> 分钟一单</template>
    </footer>
  </section>
</template>

<style scoped lang="scss">
.queue {
  display: flex;
  flex-direction: column;
  min-height: 0;
  border-right: 1px solid var(--line);
}

.scroll {
  flex: 1;
  min-height: 0;
  padding-bottom: 12px;
  overflow-y: auto;
}

.error {
  margin: 10px 12px 0;
}

h2 {
  position: sticky;
  top: 0;
  z-index: 1;
  padding: 11px 16px 7px;
  font-size: 13px;
  background: var(--bg);

  span {
    margin-left: 4px;
    color: var(--ink-3);
    font-weight: 400;
  }
}

ul + h2,
.empty + h2 {
  margin-top: 10px;
}

li {
  position: relative;
  border-top: 1px solid var(--line-soft);
  // 左边这条竖线的颜色就是风险
  border-left: 3px solid transparent;

  &:last-child {
    border-bottom: 1px solid var(--line-soft);
  }

  &:hover {
    background: var(--sunk);
  }

  &.mid {
    border-left-color: #d3a02e;
  }

  &.high {
    background: var(--high-wash);
    border-left-color: var(--high);
  }

  &.current {
    background: var(--surface);
  }

  &.current:not(.high, .mid) {
    border-left-color: var(--brand);
  }
}

.open {
  display: grid;
  gap: 2px;
  width: 100%;
  padding: 8px 14px 8px 13px;
  text-align: left;
  background: none;
  border: 0;
  cursor: pointer;

  &:focus-visible {
    outline-offset: -2px;
  }

  strong {
    font-weight: 600;
    font-size: 14px;
  }
}

.line {
  display: flex;
  gap: 8px;
  align-items: center;
  min-width: 0;
}

.sub {
  color: var(--ink-2);
  font-size: 12px;
}

// 右边给“接单”按钮留出位置，等得久、字多的时候自动换行
.times {
  flex-wrap: wrap;
  gap: 0 8px;
  padding-right: 58px;
}

.reason {
  flex: 1;
  color: var(--ink-3);
}

.take {
  position: absolute;
  right: 12px;
  bottom: 8px;
}

.unread {
  flex: none;
  min-width: 18px;
  margin-left: auto;
  padding: 0 5px;
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  background: var(--high);
  border-radius: 9px;
}

.none {
  padding: 8px 16px;
  color: var(--ink-3);
  font-size: 13px;
}

footer {
  flex: none;
  padding: 8px 16px;
  color: var(--ink-3);
  font-size: 12px;
  border-top: 1px solid var(--line);

  b {
    color: var(--ink);
    font-weight: 600;
  }
}
</style>
