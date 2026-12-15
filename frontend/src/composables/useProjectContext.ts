import { computed, onScopeDispose, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { projectApi, teamApi } from '@/api'
import { useTeamStore } from '@/stores/team'
import { ApiError, isManagerLevel, type ProjectVO, type TeamMemberVO } from '@/types'

/**
 * 项目页面的公共上下文：由路由里的 projectId 取项目（后端新增 GET /projects/{id}），
 * 再取所属团队的成员（用于把 assigneeId 映射成昵称）和我在该团队的职务。
 */
export function useProjectContext() {
  const route = useRoute()
  const teamStore = useTeamStore()

  const project = ref<ProjectVO | null>(null)
  const members = ref<TeamMemberVO[]>([])
  const state = ref<'loading' | 'ready' | 'unavailable'>('loading')
  let contextRequest = 0
  let projectRequest = 0

  onScopeDispose(() => {
    contextRequest++
    projectRequest++
  })

  const projectId = computed(() => Number(route.params.projectId))
  const level = computed(() => (project.value ? teamStore.levelIn(project.value.teamId) : null))
  const isManager = computed(() => isManagerLevel(level.value))
  const memberName = (userId: number): string =>
    members.value.find((m) => m.userId === userId)?.nickname ?? `已离开的成员 #${userId}`

  async function loadProject(): Promise<ProjectVO> {
    const request = ++projectRequest
    const id = projectId.value
    const detail = await projectApi.get(id, true)
    if (request === projectRequest && id === projectId.value) project.value = detail
    return detail
  }

  /** 进入页面时调用：项目、团队列表（取职务）、成员列表。项目不存在或不是成员时进入 unavailable */
  async function init(): Promise<void> {
    const request = ++contextRequest
    projectRequest++
    state.value = 'loading'
    project.value = null
    members.value = []
    if (!Number.isInteger(projectId.value) || projectId.value <= 0) {
      state.value = 'unavailable'
      return
    }
    try {
      const detail = await loadProject()
      if (request !== contextRequest) return
      if (!teamStore.loaded || !teamStore.levelIn(detail.teamId)) await teamStore.fetchTeams()
      if (request !== contextRequest) return
      const list = await teamApi.members(detail.teamId)
      if (request !== contextRequest) return
      members.value = list
      teamStore.setCurrent(detail.teamId)
      state.value = 'ready'
    } catch (error) {
      if (request !== contextRequest) return
      // 401 已由拦截器处理；其余（404 项目不存在/已归档、403 不是成员）统一显示不可用
      state.value = 'unavailable'
      const expected = error instanceof ApiError && [401, 403, 404].includes(error.code)
      if (!expected) ElMessage.error(error instanceof ApiError ? error.message : '加载项目失败')
    }
  }

  return { projectId, project, members, state, level, isManager, memberName, init, loadProject }
}
