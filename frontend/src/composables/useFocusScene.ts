import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { statsApi } from '@/api'
import { useTeamStore } from '@/stores/team'
import { useWsStore } from '@/stores/ws'

interface Participant {
  userId: number
  nickname: string
  taskTitle: string
  remainMinutes: number
  focusId?: number
}

export function useFocusScene() {
  const teams = useTeamStore()
  const ws = useWsStore()
  const participants = ref<Participant[]>([])
  const loading = ref(false)
  const failed = ref(false)
  const lastOutcome = ref<{ name: string; completed: boolean } | null>(null)
  const teamId = computed(() => teams.currentTeam?.id)
  let latestRequest = 0
  let sceneChanged = 0
  let outcomeTimer: number | undefined

  async function reload(): Promise<void> {
    const id = teamId.value
    if (id === undefined) return
    const request = ++latestRequest
    const revision = sceneChanged
    loading.value = true
    failed.value = false
    try {
      const online = await statsApi.online(id, true)
      if (request !== latestRequest) return
      if (sceneChanged !== revision) {
        void reload()
        return
      }
      participants.value = online.flatMap((member) => {
        if (member.taskTitle === null) return []
        const previous = participants.value.find((person) => person.userId === member.userId)
        return [{
          userId: member.userId,
          nickname: member.nickname,
          taskTitle: member.taskTitle,
          remainMinutes: member.remainMinutes,
          focusId: previous?.taskTitle === member.taskTitle ? previous.focusId : undefined,
        }]
      })
    } catch {
      if (request === latestRequest) failed.value = true
    } finally {
      if (request === latestRequest) loading.value = false
    }
  }

  const stopStarted = ws.on('FOCUS_STARTED', ({ data }) => {
    if (data.teamId !== teamId.value) return
    sceneChanged++
    participants.value = [
      ...participants.value.filter((person) => person.userId !== data.userId),
      { ...data, remainMinutes: data.planMinutes },
    ]
  })
  const stopUpdated = ws.on('FOCUS_UPDATED', ({ data }) => {
    if (data.teamId !== teamId.value) return
    const person = participants.value.find((entry) => entry.userId === data.userId)
    if (!person) {
      void reload()
      return
    }
    if (person.focusId !== undefined && person.focusId !== data.focusId) return
    sceneChanged++
    person.focusId = data.focusId
    person.remainMinutes = data.remainMinutes
  })
  const stopEnded = ws.on('FOCUS_ENDED', ({ data }) => {
    if (data.teamId !== teamId.value) return
    const person = participants.value.find((entry) => entry.userId === data.userId)
    if (person?.focusId !== undefined && person.focusId !== data.focusId) return
    sceneChanged++
    participants.value = participants.value.filter((entry) => entry.userId !== data.userId)
    if (person) {
      window.clearTimeout(outcomeTimer)
      lastOutcome.value = { name: person.nickname, completed: data.isCompleted === 1 }
      outcomeTimer = window.setTimeout(() => { lastOutcome.value = null }, 4000)
    }
  })
  const stopOnline = ws.on('ONLINE_STATUS', ({ data }) => {
    if (data.teamId !== teamId.value) return
    if (data.online) {
      void reload()
    } else {
      sceneChanged++
      participants.value = participants.value.filter((person) => person.userId !== data.userId)
    }
  })
  const stopOpen = ws.onOpen((reconnect) => { if (reconnect) void reload() })

  watch(teamId, () => {
    latestRequest++
    window.clearTimeout(outcomeTimer)
    lastOutcome.value = null
    participants.value = []
    failed.value = false
    loading.value = false
    void reload()
  }, { immediate: true })

  onBeforeUnmount(() => {
    latestRequest++
    window.clearTimeout(outcomeTimer)
    stopStarted()
    stopUpdated()
    stopEnded()
    stopOnline()
    stopOpen()
  })

  return { participants, loading, failed, lastOutcome, reload }
}
