import type {
  DocCategory,
  DocSource,
  DocStatus,
  RefundStatus,
  Risk,
  Role,
  TicketCategory,
  TicketStatus,
  UserCostLevel,
} from '@/api/types'

// 后端给的是英文代号，这里统一翻成界面上的字，免得同一个状态在两个页面叫法不一样

export const RISK_LABEL: Record<Risk, string> = { high: '高风险', mid: '中风险', low: '普通' }

export const TICKET_STATUS_LABEL: Record<TicketStatus, string> = {
  open: '没人接',
  doing: '处理中',
  done: '已解决',
}

export const REFUND_STATUS_LABEL: Record<RefundStatus, string> = {
  pending: '等客服处理',
  approved: '已同意',
  rejected: '已拒绝',
}

export const DOC_STATUS_LABEL: Record<DocStatus, string> = {
  draft: '等审核',
  published: '在用',
  obsolete: '作废',
  rejected: '没通过',
}

export const DOC_SOURCE_LABEL: Record<DocSource, string> = { manual: '人写的', ticket: '从工单来的' }

export const ROLE_LABEL: Record<Role, string> = { customer: '顾客', agent: '客服', admin: '管理员' }

export const COST_LEVEL_LABEL: Record<UserCostLevel, string> = {
  normal: '正常',
  cheap: '已换便宜模型',
  blocked: '今天不能再用',
}

export const TICKET_CATEGORIES: TicketCategory[] = ['咨询', '售后', '退款', '安全', '投诉']

export const DOC_CATEGORIES: DocCategory[] = [
  '商品使用',
  '故障排查',
  '售后政策',
  '物流发货',
  '活动优惠',
  '其他',
]

const PURPOSES: Record<string, string> = {
  answer: '回答顾客',
  suggest: '建议回复',
  draft: '写知识草稿',
  summary: '整理前情',
}
/** 后端以后加了新用途，这里还没来得及翻译时，先原样显示 */
export const purposeLabel = (purpose: string) => PURPOSES[purpose] ?? purpose

const TIERS: Record<string, string> = { main: '主力模型', cheap: '便宜模型', cache: '现成答案' }
export const tierLabel = (tier: string) => TIERS[tier] ?? tier
