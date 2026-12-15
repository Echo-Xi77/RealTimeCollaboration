<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElNotification } from 'element-plus'
import 'element-plus/es/components/notification/style/index'
import {
  ArrowDown,
  Bell,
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
import { TASK_STATUS_LABEL } from '@/types'

interface NavItem {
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

const passwordOpen = ref(false)

onMounted(() => void startSession())
function showTaskNotice(title: string, message: string) {
  notifications.refresh()
  const notice = ElNotification({
    title,
    message,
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
  { path: '/teams', label: '团队与项目', icon: Files, routes: ['teams', 'team-detail', 'projects', 'project-tasks'] },
  { path: '/my-tasks', label: '我的任务', icon: List, routes: ['my-tasks'] },
  { path: '/notifications', label: '通知中心', icon: Bell, routes: ['notifications'] },
  { path: '/focus', label: 'FOCUS WORLD', icon: Timer, routes: ['focus-world'] },
  { path: '/stats', label: '团队统计', icon: DataLine, routes: ['stats'] },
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
  if (route.params.teamId && route.name) {
    void router.push({ name: route.name, params: { ...route.params, teamId } })
  }
}

function onCommand(command: string) {
  if (command === 'password') passwordOpen.value = true
  else if (command === 'logout') void logout()
}
</script>

<template>
  <div class="shell" :class="{ 'shell--focus': route.name === 'focus-world' }">
    <aside class="shell__side">
      <div class="shell__brand">
        <span class="shell__logo mono">RTC</span>
        <span class="rtc-label">TEAM ARCHIVE</span>
      </div>

      <el-menu :default-active="activeIndex" aria-label="主要导航" router class="shell__menu">
        <el-menu-item v-for="item in mainNav" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>

        <template v-if="adminNav.length">
          <p class="shell__group rtc-label">ADMIN</p>
          <el-menu-item v-for="item in adminNav" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </aside>

    <div class="shell__main">
      <header class="shell__header">
        <div class="shell__title"><h1>{{ route.meta.title }}</h1></div>

        <div class="shell__tools">
          <el-select
            :model-value="teamStore.currentTeamId"
            aria-label="当前团队"
            placeholder="暂无团队"
            :disabled="teamStore.teams.length === 0"
            class="shell__team"
            @change="onTeamChange"
          >
            <el-option v-for="team in teamStore.teams" :key="team.id" :label="team.teamName" :value="team.id" />
          </el-select>
          <LevelTag v-if="teamStore.currentLevel" :level="teamStore.currentLevel" class="shell__level" />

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
            <span v-if="notifications.unreadCount" class="shell__unread mono" aria-hidden="true">
              {{ notifications.unreadCount > 99 ? '99+' : notifications.unreadCount }}
            </span>
          </RouterLink>

          <el-dropdown trigger="click" @command="onCommand">
            <button type="button" class="shell__user" :aria-label="`账号菜单，${displayName}`">
              <span class="shell__avatar mono">{{ initial }}</span>
              <span class="shell__name">{{ displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password" :icon="Key">修改密码</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="shell__content">
        <RouterView />
      </main>
    </div>

    <ChangePasswordDialog v-model="passwordOpen" />
    <FocusFloat v-if="route.name !== 'focus-world'" />
  </div>
</template>

<style scoped lang="scss">
.shell {
  height: 100%;
  display: grid;
  grid-template-columns: var(--rtc-sidebar-width) 1fr;

  &__side {
    background: var(--rtc-paper-2);
    border-right: var(--rtc-border-strong);
    display: flex;
    flex-direction: column;
    overflow-y: auto;
  }

  &__brand {
    padding: 16px 20px;
    border-bottom: var(--rtc-border-strong);
    display: grid;
    gap: 2px;
  }

  &__logo {
    font-size: 28px;
    font-weight: 700;
    letter-spacing: 0.1em;
    line-height: 1.1;
  }

  &__menu {
    padding: 12px 8px;
  }

  &__group {
    margin: 20px 12px 6px;
  }

  &__main {
    display: flex;
    flex-direction: column;
    min-width: 0;
    height: 100%;
  }

  &__header {
    height: var(--rtc-header-height);
    flex: none;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 0 24px;
    background: var(--rtc-card);
    border-bottom: var(--rtc-border-strong);

    h1 {
      font-size: 18px;
      line-height: 1.2;
    }
  }

  &__tools {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  &__team {
    width: 180px;
  }

  &__ws {
    display: inline-grid;
    place-items: center;
    width: 20px;
    height: 20px;

    i {
      width: 10px;
      height: 10px;
      border: 1px solid var(--rtc-ink);
    }
  }

  &__user {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 4px 8px;
    background: transparent;
    border: 1px solid transparent;
    color: var(--rtc-ink);
    font: inherit;
    cursor: pointer;

    &:hover,
    &:focus-visible {
      border-color: var(--rtc-rule-strong);
      outline: none;
    }
  }

  &__notifications {
    position: relative;
    display: inline-grid;
    place-items: center;
    width: 32px;
    height: 32px;
    flex: none;
    color: var(--rtc-ink);
    border: 1px solid transparent;

    &:hover,
    &:focus-visible,
    &.router-link-exact-active {
      border-color: var(--rtc-rule-strong);
    }
  }

  &__unread {
    position: absolute;
    top: -4px;
    right: -6px;
    min-width: 15px;
    padding: 0 3px;
    background: var(--rtc-stamp);
    color: var(--rtc-card);
    font-size: 10px;
    line-height: 15px;
    text-align: center;
  }

  &__avatar {
    width: 28px;
    height: 28px;
    display: grid;
    place-items: center;
    background: var(--rtc-ink);
    color: var(--rtc-paper);
    font-weight: 700;
  }

  &__name {
    max-width: 120px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__content {
    flex: 1;
    min-height: 0;
    overflow: auto;
  }
}

@media (max-width: 900px) {
  .shell {
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: auto minmax(0, 1fr);

    .shell__side {
      display: flex;
      flex-direction: row;
      min-width: 0;
      border-right: none;
      border-bottom: var(--rtc-border);
    }

    .shell__brand {
      align-content: center;
      padding: 0 10px;
      border: 0;

      .rtc-label { display: none; }
    }

    .shell__logo { font-size: 17px; }

    .shell__menu {
      display: flex;
      flex: 1;
      min-width: 0;
      padding: 3px 0;
      overflow-x: auto;

      :deep(.el-menu-item) {
        height: 44px;
        line-height: 44px;
        padding-inline: 9px;
      }

      :deep(.el-icon) { margin-inline-end: 4px; }
    }

    .shell__group,
    .shell__level,
    .shell__name { display: none; }

    .shell__header { gap: 8px; padding-inline: 12px; }
    .shell__header h1 { font-size: 13px; }
    .shell__team { width: clamp(88px, 26vw, 155px); }
    .shell__tools { gap: 5px; }
    .shell__user { padding-inline: 0; gap: 2px; }
    .shell__title { min-width: 0; overflow-wrap: anywhere; }
  }
}

@media (max-width: 520px) {
  .shell:not(.shell--focus) .shell__menu :deep(.el-menu-item) { flex: none; }

  .shell--focus .shell__menu {
    :deep(.el-menu-item) {
      flex: none;
      min-width: 44px;
      justify-content: center;
      font-size: 12px;
    }

    :deep(.el-menu-item:not(.is-active) > span) {
      position: absolute;
      width: 1px;
      height: 1px;
      overflow: hidden;
      clip-path: inset(50%);
      white-space: nowrap;
    }

    :deep(.el-menu-item:not(.is-active) .el-icon) { margin: 0; }
  }
}
</style>
