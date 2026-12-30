import {
  Aim,
  ChatLineSquare,
  Coin,
  DataAnalysis,
  Guide,
  Reading,
  SetUp,
  Tickets,
  User,
} from '@element-plus/icons-vue'
import type { Component } from 'vue'

export interface NavPage {
  path: string
  label: string
}

export interface NavItem {
  /** 写在图标下面，最多三个字 */
  label: string
  icon: Component
  /** 只给管理员看 */
  admin?: boolean
  /** 一项里有两个页面的，在页面标题旁边切换（见 components/PageHead.vue） */
  pages: NavPage[]
}

/** 最左边那一条菜单 */
export const NAV: NavItem[] = [
  { label: '工作台', icon: ChatLineSquare, pages: [{ path: '/desk', label: '工作台' }] },
  { label: '工单', icon: Tickets, pages: [{ path: '/tickets', label: '工单' }] },
  { label: '总览', icon: DataAnalysis, admin: true, pages: [{ path: '/overview', label: '总览' }] },
  {
    label: '知识库',
    icon: Reading,
    admin: true,
    pages: [
      { path: '/knowledge', label: '知识库' },
      { path: '/knowledge/try', label: '试搜一下' },
    ],
  },
  {
    label: '准不准',
    icon: Aim,
    admin: true,
    pages: [
      { path: '/quality', label: '答得准不准' },
      { path: '/quality/eval', label: '评测' },
    ],
  },
  { label: '费用', icon: Coin, admin: true, pages: [{ path: '/cost', label: '费用' }] },
  { label: '转人工', icon: Guide, admin: true, pages: [{ path: '/rules', label: '转人工规则' }] },
  { label: '用户', icon: User, admin: true, pages: [{ path: '/users', label: '用户' }] },
  { label: '方案', icon: SetUp, admin: true, pages: [{ path: '/versions', label: '方案切换' }] },
]

/** 当前地址属于哪一项。/knowledge/25 这种详情页也算在“知识库”里 */
export const findNav = (path: string) =>
  NAV.find((item) => item.pages.some((p) => path === p.path || path.startsWith(`${p.path}/`)))
