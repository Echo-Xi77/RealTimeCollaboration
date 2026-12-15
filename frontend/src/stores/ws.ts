import { ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/api'
import { ApiError, type WsMessageOf, type WsMessageType, type WsStatus } from '@/types'
import { tokenStorage } from '@/utils/storage'
import { WsClient } from '@/utils/ws'

type OpenHandler = (isReconnect: boolean) => void

/** 单例 WebSocket 连接：登录后连接、登出后断开；其它 store 通过 on() 订阅消息 */
export const useWsStore = defineStore('ws', () => {
  const status = ref<WsStatus>('idle')
  const openHandlers = new Set<OpenHandler>()

  const client = new WsClient({
    url: import.meta.env.VITE_WS_URL || '/api/ws',
    getToken: () => tokenStorage.get(),
    // 握手失败时浏览器拿不到状态码，重连前用一个静默的 HTTP 请求确认令牌是否还有效
    beforeReconnect: async () => {
      try {
        await authApi.info(true)
        return true
      } catch (error) {
        return !(error instanceof ApiError && error.code === 401)
      }
    },
    onStatus: (next) => {
      status.value = next
    },
    onOpen: (isReconnect) => openHandlers.forEach((handler) => handler(isReconnect)),
  })

  function connect(): void {
    client.connect()
  }

  function disconnect(): void {
    client.disconnect()
  }

  function on<T extends WsMessageType>(
    type: T,
    handler: (message: WsMessageOf<T>) => void,
  ): () => void {
    return client.on(type, handler)
  }

  /** 连接成功（含重连）后回调。断线期间的消息不会补发，订阅方应在此重新拉取 HTTP 数据 */
  function onOpen(handler: OpenHandler): () => void {
    openHandlers.add(handler)
    return () => openHandlers.delete(handler)
  }

  return { status, connect, disconnect, on, onOpen }
})
