import { http } from '@/utils/http'
import type { NotificationListQuery, NotificationVO, PageResult } from '@/types'

export const notificationApi = {
  list: (query: NotificationListQuery) =>
    http.get<PageResult<NotificationVO>>('/notifications', query, { silent: true }),
  /** 后端新增接口 */
  unreadCount: () => http.get<number>('/notifications/unread-count', undefined, { silent: true }),
  read: (id: number) => http.put<null>(`/notifications/${id}/read`),
  readAll: () => http.put<null>('/notifications/read-all'),
}
