import { http, SLOW } from './http'
import type {
  AdminUser,
  CostReport,
  Doc,
  DocCategory,
  DocDetail,
  DocForm,
  DocPage,
  DocSource,
  DocStatus,
  EvalResult,
  EvalSet,
  FeatureKey,
  FeatureVersion,
  Overview,
  Page,
  PageQuery,
  Product,
  Quality,
  Role,
  Rule,
  RuleForm,
  RuleTestResult,
  Setting,
  TryResult,
  User,
} from './types'

const BASE = '/api/admin'

export interface DocFilters {
  status?: DocStatus
  category?: DocCategory
  source?: DocSource
}

/** 只有管理员能调的接口，顺序和 docs/接口说明.md 第五节一样 */
export const adminApi = {
  overview: () => http.get<Overview>(`${BASE}/overview`),

  // 知识库
  docs: (query: PageQuery & DocFilters) => http.get<DocPage>(`${BASE}/docs`, query),
  doc: (id: number) => http.get<DocDetail>(`${BASE}/docs/${id}`),
  addDoc: (form: DocForm) => http.post<Doc>(`${BASE}/docs`, form, SLOW),
  updateDoc: (id: number, form: DocForm) => http.put<Doc>(`${BASE}/docs/${id}`, form),
  publishDoc: (id: number, form: DocForm, replaces: number[]) =>
    http.post<Doc>(`${BASE}/docs/${id}/publish`, { ...form, replaces }, SLOW),
  rejectDoc: (id: number) => http.post<unknown>(`${BASE}/docs/${id}/reject`),
  obsoleteDoc: (id: number) => http.post<unknown>(`${BASE}/docs/${id}/obsolete`),
  restoreDoc: (id: number) => http.post<unknown>(`${BASE}/docs/${id}/restore`),
  products: () => http.get<Product[]>(`${BASE}/products`),
  trySearch: (question: string, version: number) =>
    http.post<TryResult>(`${BASE}/kb/try`, { question, version }, SLOW),
  reindex: () => http.post<{ docs: number; chunks: number; took: number }>(`${BASE}/kb/reindex`, undefined, SLOW),

  // 转人工规则
  rules: () => http.get<Rule[]>(`${BASE}/rules`),
  addRule: (form: RuleForm) => http.post<unknown>(`${BASE}/rules`, form),
  updateRule: (id: number, form: RuleForm) => http.put<unknown>(`${BASE}/rules/${id}`, form),
  removeRule: (id: number) => http.delete<unknown>(`${BASE}/rules/${id}`),
  testRule: (text: string) => http.post<RuleTestResult>(`${BASE}/rules/test`, { text }),

  // 能在页面上改的数
  settings: () => http.get<Setting[]>(`${BASE}/settings`),
  saveSetting: (name: string, value: string) => http.put<unknown>(`${BASE}/settings`, { name, value }),

  // 质量、评测、费用
  quality: (days: number) => http.get<Quality>(`${BASE}/quality`, { days }),
  runEval: (set: EvalSet, kb: number, handoff: number) =>
    http.post<EvalResult>(`${BASE}/eval/run`, { set, kb, handoff }, SLOW),
  cost: (days: number) => http.get<CostReport>(`${BASE}/cost`, { days }),

  // 用户
  users: (query: PageQuery & { role?: Role }) => http.get<Page<AdminUser>>(`${BASE}/users`, query),
  addAgent: (form: Pick<User, 'username' | 'nickname'> & { password: string }) =>
    http.post<unknown>(`${BASE}/users`, form),
  setUserStatus: (id: number, status: number) => http.put<unknown>(`${BASE}/users/${id}/status`, { status }),

  // 方案切换
  versions: () => http.get<FeatureVersion[]>(`${BASE}/versions`),
  setVersion: (key: FeatureKey, version: number) => http.put<unknown>(`${BASE}/versions`, { key, version }),
}
