import { ref } from 'vue'
import { defineStore } from 'pinia'
import { notificationApi } from '@/api'
import { tokenStorage } from '@/utils/storage'

export const useNotificationStore = defineStore('notification', () => {
  const unreadCount = ref(0)
  const revision = ref(0)
  let countRequest = 0

  async function refreshUnread(): Promise<void> {
    if (!tokenStorage.get()) return
    const request = ++countRequest
    try {
      const count = await notificationApi.unreadCount()
      if (request === countRequest) unreadCount.value = count
    } catch {
      // 保留上一次成功读取的数值，下次收到事件或重新连接时刷新。
    }
  }

  function refresh(): void {
    revision.value++
    void refreshUnread()
  }

  function reset(): void {
    countRequest++
    unreadCount.value = 0
  }

  return { unreadCount, revision, refresh, refreshUnread, reset }
})
