import type { LocalDateTimeString } from './common'
import type { TaskStatus } from './task'

// WebSocket 下行消息，依据 BACKEND_AUDIT.md §6.3。信封为 { type, data }，没有 ts。

export interface WsOnlineStatus {
  type: 'ONLINE_STATUS'
  data: { userId: number; online: boolean; teamId: number }
}

export interface WsTaskAssigned {
  type: 'TASK_ASSIGNED'
  data: { taskId: number; taskTitle: string; dueTime: LocalDateTimeString | null }
}

export interface WsTaskStatusChanged {
  type: 'TASK_STATUS_CHANGED'
  data: { taskId: number; status: TaskStatus; operatorName: string }
}

export interface WsFocusStarted {
  type: 'FOCUS_STARTED'
  data: {
    focusId: number
    teamId: number
    userId: number
    nickname: string
    taskId: number
    taskTitle: string
    planMinutes: number
    startTime: LocalDateTimeString
  }
}

export interface WsFocusUpdated {
  type: 'FOCUS_UPDATED'
  data: { focusId: number; teamId: number; userId: number; remainMinutes: number }
}

export interface WsFocusEnded {
  type: 'FOCUS_ENDED'
  data: {
    focusId: number
    teamId: number
    userId: number
    durationSec: number
    isCompleted: 0 | 1
  }
}

export interface WsPong {
  type: 'PONG'
  data: Record<string, never>
}

interface ChatChange {
  teamId: number
  conversationId: number
}

export type WsMessage =
  | WsOnlineStatus
  | WsTaskAssigned
  | WsTaskStatusChanged
  | WsFocusStarted
  | WsFocusUpdated
  | WsFocusEnded
  | WsPong
  | { type: 'CHAT_MESSAGE'; data: ChatChange }
  | { type: 'CHAT_READ'; data: ChatChange }

export type WsMessageType = WsMessage['type']

export type WsMessageOf<T extends WsMessageType> = Extract<WsMessage, { type: T }>

export type WsStatus = 'idle' | 'connecting' | 'open' | 'reconnecting' | 'closed'
