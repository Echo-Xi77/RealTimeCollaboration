import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useTeamStore } from '@/stores/team'
import { isManagerLevel } from '@/types'

/**
 * 团队页面的公共上下文：从路由取 teamId，确保团队列表已加载，并给出我在该团队里的职务。
 * 团队不在 /teams/my 里（不是成员、或团队已不存在）时 notMember 为 true。
 */
export function useTeamContext() {
  const route = useRoute()
  const teamStore = useTeamStore()
  const ready = ref(false)

  const teamId = computed(() => Number(route.params.teamId))
  const validId = computed(() => Number.isInteger(teamId.value) && teamId.value > 0)
  const team = computed(() => teamStore.teams.find((item) => item.id === teamId.value) ?? null)
  const level = computed(() => team.value?.level ?? null)
  const isOwner = computed(() => level.value === 'OWNER')
  const isManager = computed(() => isManagerLevel(level.value))
  const notMember = computed(() => ready.value && (!validId.value || !team.value))

  /** 首次进入（刷新页面）时团队列表还没加载，先拉取；之后复用 store */
  async function ensureTeams(force = false): Promise<void> {
    if (force || !teamStore.loaded) {
      try {
        await teamStore.fetchTeams()
      } catch {
        // 错误已由拦截器提示，页面按"不是成员"处理
      }
    }
    ready.value = true
    if (team.value) teamStore.setCurrent(team.value.id)
  }

  return { teamId, validId, team, level, isOwner, isManager, ready, notMember, ensureTeams }
}
