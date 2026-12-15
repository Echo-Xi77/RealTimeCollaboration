import type { LocalDateTimeString, PageQuery } from './common'

/** DUE_SOON 在后端没有触发点 */
export type NotificationType = 'TASK_ASSIGNED' | 'TASK_STATUS_CHANGED' | 'DUE_SOON'

export interface NotificationListQuery extends PageQuery {
  /** true 仅未读，false 仅已读，省略为全部 */
  unread?: boolean
}

export interface NotificationVO {
  id: number
  type: NotificationType
  title: string
  content: string
  /** 关联任务 ID */
  refId: number | null
  /** 1 已读，0 未读 */
  isRead: 0 | 1
  createTime: LocalDateTimeString
}
