import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { focusApi } from '@/api'
import type { FocusProgress, FocusVO } from '@/types'
import { focusPositionStorage, tokenStorage, type FocusPosition } from '@/utils/storage'

interface FocusTask {
  id: number
  title: string
  teamId: number
}

export const useFocusStore = defineStore('focus', () => {
  const position = ref(focusPositionStorage.get())

  function moveWindow(point: FocusPosition | null) {
    position.value = point
    focusPositionStorage.set(point)
  }

  const active = ref<FocusVO | null>(null)
  const selectedTask = ref<FocusTask | null>(null)
  const progress = ref<FocusProgress>()
  const todayTotalSec = ref(0)
  const status = ref<'idle' | 'loading' | 'ready' | 'error'>('idle')
  const busy = ref(false)
  const now = ref(0)
  let requestId = 0
  let sessionId = 0
  let deadline = 0
  let clock: number | undefined

  const remainingSec = computed(() =>
    active.value ? Math.max(0, Math.ceil((deadline - now.value) / 1000)) : 0,
  )

  function setActive(record: FocusVO | null, preciseStart = false): void {
    const receivedAt = performance.now()
    if (record) {
      const upper = record.remainMinutes * 60
      const previous = active.value?.id === record.id
        ? Math.max(0, Math.ceil((deadline - receivedAt) / 1000))
        : upper
      // 服务端按分钟向上取整，只在偏离所在分钟区间时重校本地秒数。
      const seconds = preciseStart ? upper : Math.min(upper, Math.max(0, upper - 59, previous))
      deadline = receivedAt + seconds * 1000
      clock ??= window.setInterval(() => { now.value = performance.now() }, 250)
    } else {
      window.clearInterval(clock)
      clock = undefined
      deadline = 0
    }
    active.value = record
    now.value = receivedAt
  }

  async function refresh(): Promise<void> {
    if (!tokenStorage.get() || busy.value) return
    const request = ++requestId
    if (!active.value) status.value = 'loading'
    try {
      const result = await focusApi.my()
      if (request !== requestId) return
      setActive(result.ongoing)
      progress.value = result.progress
      todayTotalSec.value = result.todayTotalSec
      status.value = 'ready'
    } catch {
      if (request === requestId) status.value = 'error'
    }
  }

  function chooseTask(task: FocusTask): void {
    if (!active.value && !busy.value) selectedTask.value = task
  }

  async function start(planMinutes: number): Promise<boolean> {
    const task = selectedTask.value
    if (!task || active.value || busy.value) return false
    const session = sessionId
    requestId++
    busy.value = true
    try {
      const record = await focusApi.start({ taskId: task.id, planMinutes })
      if (session !== sessionId) return false
      setActive(record, true)
      selectedTask.value = null
      status.value = 'ready'
      return true
    } catch {
      return false
    } finally {
      if (session === sessionId) {
        busy.value = false
        void refresh()
      }
    }
  }

  async function finish(isCompleted: 0 | 1): Promise<boolean> {
    const record = active.value
    if (!record || busy.value) return false
    const session = sessionId
    requestId++
    busy.value = true
    try {
      await focusApi.finish({ focusId: record.id, isCompleted })
      if (session !== sessionId) return false
      setActive(null)
      return true
    } catch {
      return false
    } finally {
      if (session === sessionId) {
        busy.value = false
        void refresh()
      }
    }
  }

  function syncMinutes(id: number, remainMinutes: number): void {
    if (active.value?.id === id && !busy.value) {
      setActive({ ...active.value, remainMinutes })
    } else if (!active.value && !busy.value) {
      void refresh()
    }
  }

  function reset(): void {
    moveWindow(null)
    sessionId++
    requestId++
    setActive(null)
    selectedTask.value = null
    progress.value = undefined
    todayTotalSec.value = 0
    status.value = 'idle'
    busy.value = false
  }

  return { progress, position, moveWindow, active, selectedTask, todayTotalSec, status, busy, remainingSec, refresh, chooseTask, start, finish, syncMinutes, reset }
})
