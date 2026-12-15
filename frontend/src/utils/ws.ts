import type { WsMessage, WsMessageOf, WsMessageType, WsStatus } from '@/types'

type Handler<T extends WsMessageType> = (message: WsMessageOf<T>) => void
type AnyHandler = (message: WsMessage) => void

export interface WsClientOptions {
  url: string
  /** 每次（重）连接前取最新令牌；返回 null 则不连接 */
  getToken: () => string | null
  /** 心跳间隔，默认 25 秒（后端只响应客户端 PING，不主动发心跳） */
  heartbeatMs?: number
  /** 重连前的检查，返回 false 则放弃重连（例如令牌已失效） */
  beforeReconnect?: () => Promise<boolean>
  onStatus?: (status: WsStatus) => void
  /** 每次连接成功后触发（含重连）。断线期间的消息不会补发，调用方应在此重新拉取数据 */
  onOpen?: (isReconnect: boolean) => void
}

const MIN_DELAY = 1000
const MAX_DELAY = 30000

/**
 * 原生 WebSocket 客户端：心跳、指数退避重连、按消息类型分发。
 * 后端协议见 BACKEND_AUDIT.md §6：令牌通过 query 参数传递，上行只有 PING。
 */
export class WsClient {
  private socket: WebSocket | null = null
  private heartbeatTimer: number | null = null
  private reconnectTimer: number | null = null
  private attempts = 0
  private everOpened = false
  private manualClose = true
  private readonly handlers = new Map<string, Set<AnyHandler>>()

  constructor(private readonly options: WsClientOptions) {}

  connect(): void {
    this.manualClose = false
    this.open()
  }

  disconnect(): void {
    this.manualClose = true
    this.clearTimers()
    this.everOpened = false
    this.attempts = 0
    if (this.socket) {
      this.socket.onclose = null
      this.socket.close(1000)
      this.socket = null
    }
    this.emitStatus('closed')
  }

  on<T extends WsMessageType>(type: T, handler: Handler<T>): () => void {
    const set = this.handlers.get(type) ?? new Set<AnyHandler>()
    set.add(handler as AnyHandler)
    this.handlers.set(type, set)
    return () => set.delete(handler as AnyHandler)
  }

  private open(): void {
    if (this.socket && this.socket.readyState <= WebSocket.OPEN) return
    const token = this.options.getToken()
    if (!token) {
      this.emitStatus('closed')
      return
    }
    this.emitStatus(this.attempts > 0 ? 'reconnecting' : 'connecting')
    const url = new URL(this.options.url, window.location.origin)
    if (url.protocol === 'http:') url.protocol = 'ws:'
    if (url.protocol === 'https:') url.protocol = 'wss:'
    url.searchParams.set('token', token)
    const socket = new WebSocket(url)
    this.socket = socket

    socket.onopen = () => {
      const isReconnect = this.everOpened
      this.everOpened = true
      this.attempts = 0
      this.emitStatus('open')
      this.startHeartbeat()
      this.options.onOpen?.(isReconnect)
    }
    socket.onmessage = (event) => this.dispatch(event.data)
    socket.onclose = () => {
      this.stopHeartbeat()
      this.socket = null
      if (!this.manualClose) this.scheduleReconnect()
      else this.emitStatus('closed')
    }
    // onerror 之后浏览器一定会触发 onclose，重连逻辑只放在 onclose
    socket.onerror = () => undefined
  }

  private dispatch(raw: unknown): void {
    if (typeof raw !== 'string') return
    let message: WsMessage
    try {
      message = JSON.parse(raw) as WsMessage
    } catch {
      return
    }
    if (!message || typeof message.type !== 'string') return
    this.handlers.get(message.type)?.forEach((handler) => handler(message))
  }

  private scheduleReconnect(): void {
    this.emitStatus('reconnecting')
    const delay = Math.min(MAX_DELAY, MIN_DELAY * 2 ** this.attempts)
    this.attempts += 1
    this.reconnectTimer = window.setTimeout(async () => {
      this.reconnectTimer = null
      if (this.manualClose) return
      if (this.options.beforeReconnect && !(await this.options.beforeReconnect())) {
        this.manualClose = true
        this.emitStatus('closed')
        return
      }
      if (!this.manualClose) this.open()
    }, delay)
  }

  private startHeartbeat(): void {
    this.stopHeartbeat()
    this.heartbeatTimer = window.setInterval(() => {
      if (this.socket?.readyState === WebSocket.OPEN) {
        this.socket.send(JSON.stringify({ type: 'PING' }))
      }
    }, this.options.heartbeatMs ?? 25000)
  }

  private stopHeartbeat(): void {
    if (this.heartbeatTimer !== null) {
      window.clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  private clearTimers(): void {
    this.stopHeartbeat()
    if (this.reconnectTimer !== null) {
      window.clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
  }

  private emitStatus(status: WsStatus): void {
    this.options.onStatus?.(status)
  }
}
