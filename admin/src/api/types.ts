// 后端返回的数据长什么样，和 docs/接口说明.md 一一对应。
// 时间都是毫秒时间戳，金额都是元。

export interface ApiEnvelope<T> {
  code: number
  msg: string
  data: T
}

export interface Page<T> {
  total: number
  list: T[]
}

export interface PageQuery {
  page: number
  size: number
  q?: string
}

// ---------- 登录和配置 ----------

export type Role = 'customer' | 'agent' | 'admin'

export interface User {
  id: number
  username: string
  nickname: string
  role: Role
}

export interface LoginResult {
  token: string
  user: User
}

/** 四个亮点的代号：转人工、知识库、人教会它、费用 */
export type FeatureKey = 'handoff' | 'kb' | 'learn' | 'cost'

export interface ClientConfig {
  versions: Record<FeatureKey, number>
  aiDemo: boolean
  shopName: string
  botName: string
  quickQuestions: string[]
  heartbeatSeconds: number
}

// ---------- 对话 ----------

export type Risk = 'high' | 'mid' | 'low'
export type ConvStatus = 'ai' | 'waiting' | 'human' | 'closed'

export interface Conv {
  id: number
  status: ConvStatus
  title: string
  lastText: string
  lastAt: number
  createdAt: number
  customerId: number
  customerName: string
  agentId: number | null
  agentName: string | null
  ticketId: number | null
  risk: Risk | null
  reason: string | null
  rating: number | null
}

/** 出处：AI 的回答里写着 [1]，就去找 n 是 1 的这一条 */
export interface Citation {
  n: number
  docId: number
  title: string
  section: string
  snippet: string
}

export interface Order {
  id: number
  orderNo: string
  productName: string
  model: string
  amount: number
  status: string
  statusText: string
  expressCompany: string
  expressNo: string
  expressStep: string
  paidAt: number | null
  shippedAt: number | null
  signedAt: number | null
  refundable: boolean
}

export type RefundStatus = 'pending' | 'approved' | 'rejected'

interface MessageBase {
  id: number
  convId: number
  sender: 'customer' | 'ai' | 'agent' | 'system'
  senderName: string
  /** 1 有用，-1 没用，0 没点 */
  feedback: number
  at: number
}

export interface TextContent {
  text: string
  citations?: Citation[]
  /** 用的是以前答过的现成答案，没有调模型 */
  cached?: boolean
  /** 今天用得太多，换成了便宜的模型 */
  degraded?: boolean
  /** 说到一半被顾客打断 */
  stopped?: boolean
  demo?: boolean
  offerHuman?: boolean
}

export interface OrdersContent {
  text: string
  orders: Order[]
}

export interface RefundContent {
  text: string
  order: Order
  reason: string
  /** null 表示 AI 填好了，但顾客还没点提交 */
  refundId: number | null
  status: RefundStatus | null
}

// 按 type 分成三种，写 if (m.type === 'orders') 之后，编辑器就知道 content 里有 orders
export type Message =
  | (MessageBase & { type: 'text'; content: TextContent })
  | (MessageBase & { type: 'orders'; content: OrdersContent })
  | (MessageBase & { type: 'refund'; content: RefundContent })

// ---------- 工单 ----------

export type TicketStatus = 'open' | 'doing' | 'done'
export type TicketCategory = '咨询' | '售后' | '退款' | '安全' | '投诉'

/** 前情：转人工时带给客服的，省得顾客从头再说一遍 */
export interface Handoff {
  question: string
  summary: string
  tried: { q: string; a: string; feedback: number }[]
  orders: Order[]
  hint: string
}

export interface TicketRefund {
  id: number
  orderNo: string
  productName: string
  amount: number
  reason: string
  status: RefundStatus
  handleNote: string
}

export interface Ticket {
  id: number
  /** 顾客直接在订单页申请退款时，工单没有对话 */
  convId: number | null
  customerId: number
  customerName: string
  agentId: number | null
  agentName: string | null
  title: string
  category: TicketCategory
  risk: Risk
  reason: string
  status: TicketStatus
  resolution: string
  dueAt: number
  overdue: boolean
  createdAt: number
  takenAt: number | null
  doneAt: number | null
  handoff: Handoff | null
  refund: TicketRefund | null
}

export interface TicketLog {
  actor: string
  text: string
  at: number
}

export interface Desk {
  waiting: Ticket[]
  mine: Conv[]
  doneToday: number
  avgMinutes: number | null
}

export interface ConvDetail {
  conv: Conv
  messages: Message[]
  ticket: Ticket | null
  orders: Order[]
}

export interface TicketDetail {
  ticket: Ticket
  logs: TicketLog[]
  messages: Message[]
}

export interface Suggestion {
  demo: boolean
  text: string
  citations: Citation[]
}

export interface SearchHit {
  docId: number
  title: string
  section: string
  text: string
  score: number
}

// ---------- 知识库 ----------

export type DocStatus = 'draft' | 'published' | 'obsolete' | 'rejected'
export type DocSource = 'manual' | 'ticket'
export type DocCategory = '商品使用' | '故障排查' | '售后政策' | '物流发货' | '活动优惠' | '其他'

export interface Doc {
  id: number
  title: string
  category: DocCategory
  productId: number | null
  productName: string | null
  content: string
  status: DocStatus
  source: DocSource
  ticketId: number | null
  replacedBy: number | null
  hits: number
  chunks: number
  createdAt: number
  updatedAt: number
}

/** 新写、修改、审核时交给后端的内容 */
export interface DocForm {
  title: string
  category: DocCategory
  productId: number | null
  content: string
}

export interface DocPage extends Page<Doc> {
  counts: { draft: number; published: number; obsolete: number; rejected?: number }
}

export interface SimilarDoc {
  id: number
  title: string
  score: number
  content: string
}

export interface DocDetail {
  doc: Doc
  similar: SimilarDoc[]
  ticket: Ticket | null
}

export interface Product {
  id: number
  name: string
  model: string
}

export interface TryHit extends SearchHit {
  /** 在关键词、向量两路里各排第几，没进就是 null */
  keywordRank: number | null
  vectorRank: number | null
}

export interface TryResult {
  took: number
  tokens: number
  /** 搜到的够不够答。不够的话 AI 不会硬答 */
  enough: boolean
  /** 有多大把握，0 到 1。低于“转人工规则”页里设的那个数，就算不够 */
  sure: number
  hits: TryHit[]
}

// ---------- 总览、质量、费用 ----------

export interface ReasonCount {
  reason: string
  count: number
}

export interface Overview {
  today: {
    convs: number
    aiAnswers: number
    transferred: number
    autoRate: number | null
    up: number
    down: number
    tickets: number
    avgFirstReplySeconds: number | null
    tokens: number
    cost: number
  }
  days: { day: string; convs: number; transferred: number; autoRate: number | null; tokens: number; cost: number }[]
  waiting: number
  overdue: number
  reasons: ReasonCount[]
}

export interface BadAnswer {
  messageId: number
  convId: number
  question: string
  answer: string
  citations: Citation[]
  at: number
}

export interface Quality {
  answers: number
  up: number
  down: number
  transferred: number
  reasons: ReasonCount[]
  bad: BadAnswer[]
  hotDocs: { id: number; title: string; hits: number }[]
  missed: { question: string; count: number }[]
}

export type EvalSet = 'dev' | 'test'

export interface EvalRow {
  id: number
  /** answer 知识库里有，risk 必须转人工，unknown 知识库里没有、也该转 */
  kind: 'answer' | 'risk' | 'unknown'
  question: string
  want: string | null
  got: string | null
  rank: number | null
  transfer: boolean | null
  why: string | null
  ok: boolean | null
}

export interface EvalResult {
  set: EvalSet
  kb: number
  handoff: number
  total: number
  answerable: number
  found1: number | null
  found3: number | null
  cited: number | null
  shouldTransfer: number
  missed: number | null
  wrongTransfer: number | null
  avgTokens: number | null
  took: number
  /** 不是空的，说明有一部分这次没法测，这里写着为什么 */
  untested: string
  rows: EvalRow[]
}

export type UserCostLevel = 'normal' | 'cheap' | 'blocked'

export interface CostReport {
  total: {
    calls: number
    tokens: number
    cost: number
    savedTokens: number
    savedCost: number
    cacheRate: number | null
    cheapRate: number | null
  }
  days: { day: string; main: number; cheap: number; cached: number; tokens: number; cost: number }[]
  purposes: { purpose: string; calls: number; tokens: number; cost: number }[]
  users: { userId: number; nickname: string; calls: number; tokens: number; cost: number; level: UserCostLevel }[]
  prices: { tier: string; model: string; input: number; output: number }[]
}

// ---------- 规则、设置、用户、方案 ----------

export interface Rule {
  id: number
  name: string
  category: TicketCategory
  level: 'high' | 'mid'
  words: string
  /** 数据库里是 1 和 0 */
  enabled: number | boolean
  hits: number
}

export type RuleForm = Omit<Rule, 'id' | 'hits' | 'enabled'> & { enabled: number }

export interface RuleTestResult {
  level: 'high' | 'mid' | 'none'
  category: string | null
  rule: string | null
  word: string | null
}

export interface Setting {
  name: string
  value: string
  note: string
}

export interface AdminUser extends User {
  status: number
  createdAt: number
}

export interface FeatureVersion {
  key: FeatureKey
  name: string
  current: number
  options: { version: number; title: string; desc: string }[]
}
