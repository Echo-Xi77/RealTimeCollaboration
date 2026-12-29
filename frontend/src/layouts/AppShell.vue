<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElNotification } from 'element-plus'
import 'element-plus/es/components/notification/style/index'
import {
  ArrowDown,
  Bell,
  ChatDotRound,
  DataLine,
  Document,
  Files,
  Key,
  List,
  Lock,
  SwitchButton,
  Timer,
  User,
} from '@element-plus/icons-vue'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'
import FocusFloat from '@/components/focus/FocusFloat.vue'
import LevelTag from '@/components/LevelTag.vue'
import { logout, startSession } from '@/session'
import { useAuthStore } from '@/stores/auth'
import { useFocusStore } from '@/stores/focus'
import { useNotificationStore } from '@/stores/notification'
import { useTeamStore } from '@/stores/team'
import { useWsStore } from '@/stores/ws'
import MobileIsland from '@/components/MobileIsland.vue'
import { TASK_STATUS_LABEL } from '@/types'

import { useNarrowScreen } from '@/composables/useNarrowScreen'

interface NavItem {
  short?: string
  path: string
  label: string
  icon: Component
  /** 属于该入口的路由名，用于高亮 */
  routes: string[]
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const teamStore = useTeamStore()
const ws = useWsStore()
const notifications = useNotificationStore()
const focus = useFocusStore()
const activeNotices = new Set<ReturnType<typeof ElNotification>>()

const narrow = useNarrowScreen()
const content = ref<HTMLElement>()
watch(() => route.path, () => content.value?.scrollTo(0, 0), { flush: 'post' })

const passwordOpen = ref(false)

onMounted(() => void startSession())
function showTaskNotice(title: string, message: string) {
  notifications.refresh()
  if (narrow.value) activeNotices.forEach(item => item.close())
  const notice = ElNotification({
    title,
    message,
    duration: narrow.value ? 2400 : 4500,
    customClass: 'rtc-task-notice',
    onClose: () => activeNotices.delete(notice),
  })
  activeNotices.add(notice)
}

const offAssigned = ws.on('TASK_ASSIGNED', ({ data }) => {
  showTaskNotice('任务指派', data.taskTitle)
})
const offChanged = ws.on('TASK_STATUS_CHANGED', ({ data }) => {
  const label = TASK_STATUS_LABEL[data.status]
  showTaskNotice('任务状态已更新', `${data.operatorName || '团队成员'}将任务 #${data.taskId} 更新为${label}`)
})
const offOpen = ws.onOpen((isReconnect) => {
  if (isReconnect) {
    notifications.refresh()
    void focus.refresh()
  }
})
const isOwnFocus = (userId: number) => userId === auth.info?.userId
const offFocusStarted = ws.on('FOCUS_STARTED', ({ data }) => {
  if (isOwnFocus(data.userId)) void focus.refresh()
})
const offFocusUpdated = ws.on('FOCUS_UPDATED', ({ data }) => {
  if (isOwnFocus(data.userId)) focus.syncMinutes(data.focusId, data.remainMinutes)
})
const offFocusEnded = ws.on('FOCUS_ENDED', ({ data }) => {
  if (isOwnFocus(data.userId)) void focus.refresh()
})

onBeforeUnmount(() => {
  offAssigned()
  offChanged()
  offOpen()
  offFocusStarted()
  offFocusUpdated()
  offFocusEnded()
  activeNotices.forEach((notice) => notice.close())
  ws.disconnect()
})

const mainNav: NavItem[] = [
  { path: '/teams', label: '团队与项目', short: '团队', icon: Files, routes: ['teams', 'team-detail', 'projects', 'project-tasks'] },
  { path: '/my-tasks', label: '我的任务', short: '任务', icon: List, routes: ['my-tasks'] },
  { path: '/notifications', label: '通知中心', short: '通知', icon: Bell, routes: ['notifications'] },
  { path: '/chat', label: '团队聊天', short: '聊天', icon: ChatDotRound, routes: ['chat'] },
  { path: '/focus', label: '番茄钟', short: '专注', icon: Timer, routes: ['focus-world'] },
  { path: '/stats', label: '团队统计', short: '统计', icon: DataLine, routes: ['stats'] },
]

// 管理入口只看全局权限码；普通用户 permCodes 为空，不会看到这一组
const adminNav = computed<NavItem[]>(() => {
  const items: NavItem[] = []
  if (auth.canManageUsers) {
    items.push({ path: '/admin/users', label: '用户管理', icon: User, routes: ['admin-users'] })
  }
  if (auth.canManageRoles) {
    items.push({ path: '/admin/roles', label: '角色与权限', icon: Lock, routes: ['admin-roles'] })
  }
  if (auth.canViewLogs) {
    items.push({ path: '/admin/logs', label: '操作日志', icon: Document, routes: ['admin-logs'] })
  }
  return items
})

const activeIndex = computed(() => {
  const all = [...mainNav, ...adminNav.value]
  return all.find((item) => item.routes.includes(String(route.name)))?.path ?? ''
})

const wsView = computed(() => {
  switch (ws.status) {
    case 'open':
      return { label: '实时连接正常', color: 'var(--rtc-olive)' }
    case 'connecting':
    case 'reconnecting':
      return { label: '实时连接中…', color: 'var(--rtc-amber)' }
    default:
      return { label: '实时连接已断开', color: 'var(--rtc-stamp)' }
  }
})

const displayName = computed(() => auth.info?.nickname || auth.info?.username || '')
const initial = computed(() => displayName.value.slice(0, 1).toUpperCase())

/** 在团队页面里切换团队时，直接跳到同一页面的另一个团队；其它页面只切换"当前团队" */
function onTeamChange(teamId: number) {
  teamStore.setCurrent(teamId)
  if (route.name === 'project-tasks') {
    void router.push({ name: 'projects', params: { teamId } })
  } else if (route.params.teamId && route.name) {
    void router.push({ name: route.name, params: { ...route.params, teamId } })
  }
}

function onCommand(command: string) {
  if (command === 'password') passwordOpen.value = true
  else if (command === 'logout') void logout()
  else if (adminNav.value.some(item => item.path === command)) void router.push(command)
}
</script>

<template>
  <div class="shell" :class="{ 'shell--focus': route.name === 'focus-world' }">
    <aside v-if="!narrow" class="shell__side">
      <div class="shell__brand">
        <span class="shell__logo">RTC</span>
        <span class="shell__tag">团队协作</span>
      </div>

      <el-menu :default-active="activeIndex" aria-label="主要导航" router class="shell__menu">
        <el-menu-item v-for="item in mainNav" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>

        <template v-if="adminNav.length">
          <p class="shell__group">管理</p>
          <el-menu-item v-for="item in adminNav" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </aside>

    <div class="shell__main">
      <MobileIsland v-if="narrow" />
      <header class="shell__header">
        <div class="shell__title"><h1>{{ route.meta.title }}</h1></div>

        <div class="shell__tools">
          <el-select
            v-if="route.name !== 'chat'"
            :model-value="teamStore.currentTeamId"
            aria-label="当前团队"
            placeholder="暂无团队"
            :disabled="teamStore.teams.length === 0"
            class="shell__team"
            @change="onTeamChange"
          >
            <el-option v-for="team in teamStore.teams" :key="team.id" :label="team.teamName" :value="team.id" />
          </el-select>
          <LevelTag v-if="route.name !== 'chat' && teamStore.currentLevel" :level="teamStore.currentLevel" class="shell__level" />

          <el-tooltip :content="wsView.label" placement="bottom">
            <span class="shell__ws" role="status" :aria-label="wsView.label">
              <i :style="{ background: wsView.color }" />
            </span>
          </el-tooltip>

          <RouterLink
            :to="{ name: 'notifications' }"
            class="shell__notifications"
            :aria-label="`通知中心，${notifications.unreadCount} 条未读`"
            title="通知中心"
          >
            <el-icon><Bell /></el-icon>
            <span v-if="notifications.unreadCount" class="shell__unread" aria-hidden="true">
              {{ notifications.unreadCount > 99 ? '99+' : notifications.unreadCount }}
            </span>
          </RouterLink>

          <el-dropdown trigger="click" @command="onCommand">
            <button type="button" class="shell__user" :aria-label="`账号菜单，${displayName}`">
              <span class="shell__avatar">{{ initial }}</span>
              <span class="shell__name">{{ displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item
                  v-for="item in narrow ? adminNav : []"
                  :key="item.path"
                  :command="item.path"
                  :icon="item.icon"
                >{{ item.label }}</el-dropdown-item>
                <el-dropdown-item command="password" :icon="Key">修改密码</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main ref="content" class="shell__content">
        <RouterView />
      </main>
      <FocusFloat v-if="!narrow && focus.active && (route.name !== 'focus-world' || focus.position)" />
    </div>

    <nav v-if="narrow" class="mobile-nav" aria-label="工作台">
      <RouterLink
        v-for="item in mainNav"
        :key="item.path"
        :to="item.path"
        :class="{ selected: activeIndex === item.path }"
        :aria-current="activeIndex === item.path ? 'page' : undefined"
      >
        <el-icon aria-hidden="true"><component :is="item.icon" /></el-icon>
        <span>{{ item.short }}</span>
        <span v-if="item.path === '/notifications' && notifications.unreadCount" class="mobile-nav__badge">
          {{ notifications.unreadCount > 99 ? '99+' : notifications.unreadCount }}
        </span>
      </RouterLink>
    </nav>
    <ChangePasswordDialog v-model="passwordOpen" />
  </div>
</template>

<style scoped>
.shell {
  grid-template-columns: var(--rtc-sidebar-width) 1fr;
  height: 100%;
  display: grid;
}

.shell__side {
  border-right: var(--rtc-border);
  background: #10110f;
  flex-direction: column;
  display: flex;
  overflow-y: auto;
}

.shell__brand {
  min-height: var(--rtc-header-height);
  border-bottom: var(--rtc-border);
  align-items: center;
  gap: 18px;
  padding: 0 28px;
  display: flex;
}

.shell__logo {
  font: 400 36px/1 var(--rtc-font-display);
  letter-spacing: -.105em;
  color: var(--rtc-text);
}

.shell__tag {
  border-left: var(--rtc-border-strong);
  letter-spacing: .12em;
  color: var(--rtc-primary);
  padding-left: 14px;
  font-size: 12px;
}

.shell__menu {
  --el-menu-bg-color: transparent;
  --el-menu-text-color: var(--rtc-text-dim);
  --el-menu-hover-bg-color: #dfc3910f;
  --el-menu-hover-text-color: var(--rtc-text);
  --el-menu-active-color: var(--rtc-primary);
  --el-menu-border-color: transparent;
  border-right: none;
  padding: 22px 12px;
}

.shell__menu :deep(.el-menu-item) {
  border-radius: var(--rtc-radius);
  height: 46px;
  font-family: var(--rtc-font-sans);
  letter-spacing: .08em;
  text-transform: uppercase;
  margin-bottom: 5px;
  font-size: 13px;
  font-weight: 600;
  position: relative;
}

.shell__menu :deep(.el-menu-item.is-active) {
  color: var(--rtc-primary);
  border-left: 2px solid var(--rtc-primary);
  padding-left: calc(var(--el-menu-base-level-padding) - 2px);
  background: #dfc3911a;
}

.shell__menu :deep(.el-menu-item:not(.is-active)) {
  border-left: 2px solid #0000;
}

.shell__group {
  font-family: var(--rtc-font-sans);
  letter-spacing: .14em;
  text-transform: uppercase;
  color: var(--rtc-text-dim);
  border-top: 1px solid var(--rtc-rule);
  margin: 20px 12px 4px;
  padding-top: 10px;
  font-size: 12px;
  font-weight: 700;
}

.shell__main {
  flex-direction: column;
  min-width: 0;
  height: 100%;
  display: flex;
}

.shell__header {
  height: var(--rtc-header-height);
  border-bottom: var(--rtc-border);
  background: #171714;
  flex: none;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 0 24px;
  display: flex;
}

.shell__header h1 {
  font-family: var(--rtc-font-sans);
  letter-spacing: .1em;
  text-transform: uppercase;
  color: var(--rtc-text-2);
  font-size: 13px;
  font-weight: 700;
}

.shell--focus .shell__header {
  background: var(--rtc-bg);
  border-bottom-color: #dfc3911a;
}

.shell__tools {
  align-items: center;
  gap: 10px;
  display: flex;
}

.shell__team {
  width: 174px;
}

.shell__ws {
  cursor: default;
  place-items: center;
  width: 20px;
  height: 20px;
  display: inline-grid;
}

.shell__ws i {
  border-radius: 50%;
  width: 7px;
  height: 7px;
}

.shell__user {
  border: 1px solid var(--rtc-rule-strong);
  border-radius: var(--rtc-radius);
  color: var(--rtc-text-2);
  font: inherit;
  font-family: var(--rtc-font-sans);
  letter-spacing: .06em;
  cursor: pointer;
  background: 0 0;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 4px;
  font-size: 13px;
  font-weight: 600;
  transition: border-color .15s,color .15s;
  display: flex;
}

.shell__user:hover,.shell__user:focus-visible {
  border-color: var(--rtc-primary);
  color: var(--rtc-primary);
  outline: none;
}

.shell__notifications {
  width: 32px;
  height: 32px;
  color: var(--rtc-text-2);
  border: 1px solid var(--rtc-rule);
  border-radius: var(--rtc-radius);
  flex: none;
  place-items: center;
  transition: border-color .15s,color .15s;
  display: inline-grid;
  position: relative;
}

.shell__notifications:hover,.shell__notifications:focus-visible,.shell__notifications.router-link-exact-active {
  border-color: var(--rtc-primary);
  color: var(--rtc-primary);
}

.shell__unread {
  border-radius: var(--rtc-radius);
  background: var(--rtc-primary);
  min-width: 16px;
  color: var(--rtc-bg);
  font-family: var(--rtc-font-sans);
  text-align: center;
  padding: 0 4px;
  font-size: 10px;
  font-weight: 900;
  line-height: 16px;
  position: absolute;
  top: -5px;
  right: -5px;
}

.shell__avatar {
  border-radius: var(--rtc-radius);
  background: var(--rtc-primary);
  width: 26px;
  height: 26px;
  color: var(--rtc-bg);
  font-family: var(--rtc-font-sans);
  place-items: center;
  font-size: 12px;
  font-weight: 900;
  display: grid;
}

.shell__name {
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 110px;
  overflow: hidden;
}

.shell__content {
  background-color: var(--rtc-bg);
  background-image: radial-gradient(at 70% 0,#dfc3910d,#0000 60%);
  flex: 1;
  min-height: 0;
  overflow: auto;
}

.mobile-nav {
  display: none;
}

@media (max-width: 900px) {
  .shell {
    height: 100dvh;
    padding: env(safe-area-inset-top) env(safe-area-inset-right) 0 env(safe-area-inset-left);
    grid-template-rows: minmax(0,1fr) auto;
    grid-template-columns: minmax(0,1fr);
  }

  .shell .shell__side,.shell .shell__level,.shell .shell__name,.shell .shell__notifications {
    display: none;
  }

  .shell .shell__header {
    gap: 8px;
    height: 60px;
    padding: 0 12px;
  }

  .shell .shell__title {
    min-width: 0;
  }

  .shell .shell__title h1 {
    overflow-wrap: anywhere;
    font-size: 16px;
  }

  .shell .shell__team {
    width: clamp(104px,36vw,210px);
  }

  .shell .shell__tools {
    gap: 4px;
  }

  .shell .shell__user {
    min-height: 44px;
    padding: 4px;
  }

  .shell .shell__avatar {
    width: 30px;
    height: 30px;
  }

  .shell .shell__content {
    scroll-padding-block: 16px;
  }

  .mobile-nav {
    padding-bottom: env(safe-area-inset-bottom);
    border-top: var(--rtc-border);
    background: var(--rtc-surface);
    grid-template-columns: repeat(6,minmax(0,1fr));
    display: grid;
  }

  .mobile-nav a {
    min-height: 60px;
    color: var(--rtc-text-2);
    align-content: center;
    justify-items: center;
    gap: 3px;
    font-size: 12px;
    text-decoration: none;
    display: grid;
    position: relative;
  }

  .mobile-nav .el-icon {
    font-size: 21px;
  }

  .mobile-nav .selected,.mobile-nav a:active {
    color: var(--rtc-primary);
    background: var(--rtc-primary-soft);
  }

  .mobile-nav .selected:before {
    content: "";
    background: currentColor;
    width: 28px;
    height: 2px;
    position: absolute;
    top: 0;
  }

  .mobile-nav__badge {
    background: var(--rtc-primary);
    color: var(--rtc-bg);
    border-radius: 9px;
    padding: 0 4px;
    font-size: 11px;
    font-weight: 800;
    position: absolute;
    top: 4px;
    left: 57%;
  }

}

@media (max-width: 900px) and (max-height: 480px) {
  .shell .shell__header {
    height: 48px;
  }

  .mobile-nav a {
    justify-content: center;
    align-items: center;
    gap: 6px;
    min-height: 44px;
    display: flex;
  }

}
</style>
