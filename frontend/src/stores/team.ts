import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { teamApi } from '@/api'
import { isManagerLevel, type TeamSummaryVO } from '@/types'

const CURRENT_TEAM_KEY = 'rtc.currentTeamId'

export const useTeamStore = defineStore('team', () => {
  const teams = ref<TeamSummaryVO[]>([])
  const currentTeamId = ref<number | null>(
    Number(localStorage.getItem(CURRENT_TEAM_KEY)) || null,
  )
  const loaded = ref(false)
  const loadError = ref('')
  let teamRequest = 0
  let pendingRequest: Promise<void> | null = null

  const currentTeam = computed(
    () => teams.value.find((team) => team.id === currentTeamId.value) ?? null,
  )
  /** 当前团队里我的职务，用于按钮显隐（以服务端校验为准） */
  const currentLevel = computed(() => currentTeam.value?.level ?? null)
  const isManager = computed(() => isManagerLevel(currentLevel.value))
  const isOwner = computed(() => currentLevel.value === 'OWNER')

  function fetchTeams(): Promise<void> {
    if (pendingRequest) return pendingRequest
    const request = ++teamRequest
    pendingRequest = loadTeams(request).finally(() => {
      if (request === teamRequest) pendingRequest = null
    })
    return pendingRequest
  }

  async function loadTeams(request: number): Promise<void> {
    loadError.value = ''
    try {
      const list = await teamApi.my()
      if (request !== teamRequest) return
      teams.value = list
    } catch (failure) {
      if (request !== teamRequest) return
      loadError.value = failure instanceof Error ? failure.message : '团队加载失败'
      throw failure
    }
    loaded.value = true
    // 当前团队已不存在（被移除等）时回退到第一个团队
    if (!currentTeam.value) {
      setCurrent(teams.value[0]?.id ?? null)
    }
  }

  function setCurrent(teamId: number | null): void {
    currentTeamId.value = teamId
    if (teamId === null) localStorage.removeItem(CURRENT_TEAM_KEY)
    else localStorage.setItem(CURRENT_TEAM_KEY, String(teamId))
  }

  function levelIn(teamId: number): TeamSummaryVO['level'] | null {
    return teams.value.find((team) => team.id === teamId)?.level ?? null
  }

  function reset(): void {
    teamRequest++
    pendingRequest = null
    teams.value = []
    loaded.value = false
    loadError.value = ''
    setCurrent(null)
  }

  return {
    teams,
    currentTeamId,
    currentTeam,
    currentLevel,
    isManager,
    isOwner,
    loaded,
    loadError,
    fetchTeams,
    setCurrent,
    levelIn,
    reset,
  }
})
