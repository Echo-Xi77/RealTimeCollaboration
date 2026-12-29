import type { LocalDateTimeString } from './common'
export type ChatConversationType = 'DIRECT' | 'GROUP'
export interface ChatConversationVO {
  id: number
  teamId: number
  type: ChatConversationType
  name: string | null
  ownerId: number
  lastMessage: string | null
  lastMessageTime: LocalDateTimeString | null
  unreadCount: number
  memberCount: number
}
export interface ChatMessageVO {
  id: number
  conversationId: number
  teamId: number
  senderId: number
  senderName: string
  content: string
  messageType: string
  createTime: LocalDateTimeString
}
export interface ChatDirectRequest {
  userId: number
}
export interface ChatGroupCreateRequest {
  name: string
  userIds: number[]
}
