import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/api'
import { ENFORCED_PERMS, type AuthInfoVO, type LoginRequest } from '@/types'
import { tokenStorage } from '@/utils/storage'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(tokenStorage.get())
  const info = ref<AuthInfoVO | null>(null)
  let infoRequest = 0

  const isLoggedIn = computed(() => !!token.value)
  const permCodes = computed(() => info.value?.permCodes ?? [])
  const roles = computed(() => info.value?.roles ?? [])

  /**
   * 只有 ADMIN 角色绑定了权限码，普通用户 permCodes 为空；
   * 业务页面对所有登录用户开放，permCodes 只用来判断三个管理入口。
   */
  const hasPerm = (code: string): boolean => permCodes.value.includes(code)
  const canManageUsers = computed(() => hasPerm(ENFORCED_PERMS.userManage))
  const canManageRoles = computed(() => hasPerm(ENFORCED_PERMS.roleManage))
  const canViewLogs = computed(() => hasPerm(ENFORCED_PERMS.logView))
  const hasAdminEntry = computed(
    () => canManageUsers.value || canManageRoles.value || canViewLogs.value,
  )

  async function login(body: LoginRequest): Promise<void> {
    const result = await authApi.login(body)
    token.value = result.token
    tokenStorage.set(result.token)
    await fetchInfo()
  }

  async function fetchInfo(silent = false): Promise<AuthInfoVO> {
    const request = ++infoRequest
    const sessionToken = token.value
    const result = await authApi.info(silent)
    if (request === infoRequest && sessionToken === token.value) info.value = result
    return result
  }

  /** 清理本地登录态（不请求后端，后端没有登出接口） */
  function clearSession(): void {
    infoRequest++
    token.value = null
    info.value = null
    tokenStorage.clear()
  }

  return {
    token,
    info,
    isLoggedIn,
    permCodes,
    roles,
    hasPerm,
    canManageUsers,
    canManageRoles,
    canViewLogs,
    hasAdminEntry,
    login,
    fetchInfo,
    clearSession,
  }
})
