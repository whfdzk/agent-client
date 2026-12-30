import { createRouter, createWebHistory } from 'vue-router'
import { useSessionStore } from '@/stores/session'
import { setPageTitle } from '@/utils/attention'

export const router = createRouter({
  history: createWebHistory(),
  // 每个页面用 import() 引入，打开哪个才下载哪个，客服就不用等管理员的图表库
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/login/LoginView.vue'),
      meta: { title: '登录', public: true },
    },
    {
      path: '/',
      component: () => import('@/layouts/FrameLayout.vue'),
      // 客服登录后直接干活，管理员先看总览
      redirect: () => (useSessionStore().isAdmin ? '/overview' : '/desk'),
      children: [
        { path: 'desk', component: () => import('@/views/desk/DeskView.vue'), meta: { title: '工作台' } },
        { path: 'tickets', component: () => import('@/views/tickets/TicketsView.vue'), meta: { title: '工单' } },
        // 下面的都只有管理员能进。这里挡一道只是为了不让客服看到一堆报错，真正管权限的是后端
        { path: 'overview', component: () => import('@/views/overview/OverviewView.vue'), meta: { title: '总览', admin: true } },
        { path: 'knowledge', component: () => import('@/views/knowledge/DocsView.vue'), meta: { title: '知识库', admin: true } },
        { path: 'knowledge/new', component: () => import('@/views/knowledge/DocView.vue'), meta: { title: '写一篇', admin: true } },
        { path: 'knowledge/try', component: () => import('@/views/knowledge/TryView.vue'), meta: { title: '试搜一下', admin: true } },
        { path: 'knowledge/:id(\\d+)', component: () => import('@/views/knowledge/DocView.vue'), meta: { title: '文章', admin: true } },
        { path: 'quality', component: () => import('@/views/quality/QualityView.vue'), meta: { title: '答得准不准', admin: true } },
        { path: 'quality/eval', component: () => import('@/views/quality/EvalView.vue'), meta: { title: '评测', admin: true } },
        { path: 'cost', component: () => import('@/views/cost/CostView.vue'), meta: { title: '费用', admin: true } },
        { path: 'rules', component: () => import('@/views/rules/RulesView.vue'), meta: { title: '转人工规则', admin: true } },
        { path: 'users', component: () => import('@/views/users/UsersView.vue'), meta: { title: '用户', admin: true } },
        { path: 'versions', component: () => import('@/views/versions/VersionsView.vue'), meta: { title: '方案切换', admin: true } },
      ],
    },
    {
      path: '/:rest(.*)*',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { title: '页面不存在', public: true },
    },
  ],
})

router.beforeEach((to) => {
  const session = useSessionStore()
  if (to.name === 'login' && session.loggedIn) return '/'
  // 记下原来想去哪，登录完直接带过去
  if (!to.meta.public && !session.loggedIn) return { name: 'login', query: { next: to.fullPath } }
  if (to.meta.admin && !session.isAdmin) return '/desk'
})

router.afterEach((to) => setPageTitle(to.meta.title))
