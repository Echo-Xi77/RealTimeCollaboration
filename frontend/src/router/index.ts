import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ENFORCED_PERMS } from '@/types'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    /** 计划实现该页面的阶段（见 BACKEND_AUDIT.md §11） */
    phase?: string
    /** 无需登录 */
    public?: boolean
    /** 需要的全局权限码（仅 user:manage / role:manage / log:view 有后端校验） */
    perm?: string
    /** 错误页状态码 */
    errorCode?: 403 | 404
  }
}

const ErrorPage = () => import('@/views/ErrorView.vue')

// 登录后的页面都挂在 AppShell 下
const shellChildren: RouteRecordRaw[] = [
  { path: '', redirect: { name: 'teams' } },
  {
    path: '/teams',
    name: 'teams',
    component: () => import('@/views/teams/TeamsView.vue'),
    meta: { title: '我的团队' },
  },
  {
    path: '/teams/:teamId',
    name: 'team-detail',
    component: () => import('@/views/teams/TeamDetailView.vue'),
    meta: { title: '成员与设置' },
  },
  {
    path: '/teams/:teamId/projects',
    name: 'projects',
    component: () => import('@/views/teams/ProjectsView.vue'),
    meta: { title: '项目' },
  },
  {
    path: '/projects/:projectId/tasks',
    name: 'project-tasks',
    component: () => import('@/views/tasks/ProjectTasksView.vue'),
    meta: { title: '项目任务' },
  },
  {
    path: '/my-tasks',
    name: 'my-tasks',
    component: () => import('@/views/tasks/MyTasksView.vue'),
    meta: { title: '我的任务' },
  },
  {
    path: '/notifications',
    name: 'notifications',
    component: () => import('@/views/notifications/NotificationsView.vue'),
    meta: { title: '通知中心' },
  },
  {
    path: '/chat',
    name: 'chat',
    component: () => import('@/views/chat/TeamChatView.vue'),
    meta: { title: '团队聊天' },
  },
  {
    path: '/focus',
    name: 'focus-world',
    component: () => import('@/views/focus/FocusWorldView.vue'),
    meta: { title: '番茄钟' },
  },
  {
    path: '/stats',
    name: 'stats',
    component: () => import('@/views/stats/TeamStatsView.vue'),
    meta: { title: '团队统计' },
  },
  {
    path: '/admin/users',
    name: 'admin-users',
    component: () => import('@/views/admin/AdminUsersView.vue'),
    meta: { title: '用户管理', perm: ENFORCED_PERMS.userManage },
  },
  {
    path: '/admin/roles',
    name: 'admin-roles',
    component: () => import('@/views/admin/AdminRolesView.vue'),
    meta: { title: '角色与权限', perm: ENFORCED_PERMS.roleManage },
  },
  {
    path: '/admin/logs',
    name: 'admin-logs',
    component: () => import('@/views/admin/AdminLogsView.vue'),
    meta: { title: '操作日志', perm: ENFORCED_PERMS.logView },
  },
  { path: '403', name: 'forbidden', component: ErrorPage, meta: { title: '无权访问', errorCode: 403 } },
]

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'landing',
    component: () => import('@/views/LandingView.vue'),
    meta: { title: 'RTC 团队协作', public: true },
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/auth/RegisterView.vue'),
    meta: { title: '注册', public: true },
  },
  // Use a non-empty parent path so the anonymous landing page owns `/`.
  // Absolute child paths keep the existing public URLs such as `/teams`.
  { path: '/workspace', component: () => import('@/layouts/AppShell.vue'), children: shellChildren },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: ErrorPage,
    meta: { title: '页面不存在', errorCode: 404, public: true },
  },
]

// 主题预览页只在开发环境注册
if (import.meta.env.DEV) {
  routes.unshift({
    path: '/dev/theme',
    name: 'dev-theme',
    component: () => import('@/views/dev/ThemePreviewView.vue'),
    meta: { title: '主题预览', public: true },
  })
}

export const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (to.meta.public) {
    if (auth.isLoggedIn && (to.name === 'login' || to.name === 'register')) {
      return { name: 'teams' }
    }
    return true
  }

  if (!auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  // 刷新页面后令牌还在、用户信息已丢，先恢复；失败（令牌失效）时拦截器会清理登录态
  if (!auth.info) {
    try {
      await auth.fetchInfo(true)
    } catch {
      auth.clearSession()
      return { name: 'login', query: { redirect: to.fullPath } }
    }
  }

  if (to.meta.perm && !auth.hasPerm(to.meta.perm)) {
    return { name: 'forbidden' }
  }
  return true
})

// 懒加载的页面模块加载失败（通常是部署新版本后旧资源已不存在，或开发服务器重新预构建）：整页刷新一次。
// 用 sessionStorage 标记避免真的离线时无限刷新。
router.onError((error, to) => {
  const message = String((error as Error)?.message ?? error)
  const isChunkError =
    message.includes('dynamically imported module') || message.includes('Importing a module script failed')
  if (isChunkError && !sessionStorage.getItem('rtc.chunkReload')) {
    sessionStorage.setItem('rtc.chunkReload', '1')
    window.location.assign(to.fullPath)
  } else {
    console.error(error)
  }
})
router
  .isReady()
  .then(() => sessionStorage.removeItem('rtc.chunkReload'))
  .catch(() => undefined)

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · RTC` : 'RTC · 团队协作'
})
