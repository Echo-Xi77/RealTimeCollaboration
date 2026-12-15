import { router } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { useFocusStore } from '@/stores/focus'
import { useNotificationStore } from '@/stores/notification'
import { useTeamStore } from '@/stores/team'
import { useWsStore } from '@/stores/ws'

/** 登录后的会话初始化：拉取团队及未读数，建立 WebSocket */
export async function startSession(): Promise<void> {
  useWsStore().connect()
  void useNotificationStore().refreshUnread()
  void useFocusStore().refresh()
  try {
    await useTeamStore().fetchTeams()
  } catch {
    // 团队列表加载失败不应阻塞外壳渲染，用户可在团队页重试
  }
}

/** 清理本地会话：断开 WebSocket、清空团队与登录态。后端没有登出接口，令牌只在本地丢弃 */
export function endSession(): void {
  useWsStore().disconnect()
  useNotificationStore().reset()
  useFocusStore().reset()
  useTeamStore().reset()
  useAuthStore().clearSession()
}

/** 主动登出 */
export async function logout(): Promise<void> {
  endSession()
  await router.replace({ name: 'login' })
}

/** 令牌失效（401）：清理会话并回到登录页，登录后回到原位置 */
export function handleUnauthorized(): void {
  const current = router.currentRoute.value
  endSession()
  if (current.name !== 'login') {
    void router.replace({ name: 'login', query: { redirect: current.fullPath } })
  }
}
