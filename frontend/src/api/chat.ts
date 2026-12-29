import { http } from '@/utils/http'
import type { ChatConversationVO, ChatDirectRequest, ChatGroupCreateRequest, ChatMessageVO } from '@/types'
export const chatApi = {
  conversations: (teamId: number) =>
    http.get<ChatConversationVO[]>(`/teams/${teamId}/chat/conversations`),
  direct: (teamId: number, body: ChatDirectRequest) =>
    http.post<ChatConversationVO>(`/teams/${teamId}/chat/direct`, body),
  group: (teamId: number, body: ChatGroupCreateRequest) =>
    http.post<ChatConversationVO>(`/teams/${teamId}/chat/groups`, body),
  latest: (conversationId: number) =>
    http.get<ChatMessageVO[]>(`/chat/conversations/${conversationId}/messages`, { limit: 1 }, { silent: true }),
  messages: (conversationId: number, before?: number) =>
    http.get<ChatMessageVO[]>(`/chat/conversations/${conversationId}/messages`, { before }),
  send: (conversationId: number, content: string) =>
    http.post<ChatMessageVO>(`/chat/conversations/${conversationId}/messages`, { content }),
  read: (conversationId: number, messageId: number) =>
    http.post<null>(`/chat/conversations/${conversationId}/read?messageId=${messageId}`),
}
