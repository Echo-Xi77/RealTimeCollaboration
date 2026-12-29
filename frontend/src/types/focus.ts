import type { LocalDateTimeString } from './common'

export interface FocusStartRequest {
  taskId: number
  /** 1–1440 */
  planMinutes: number
}

export interface FocusFinishRequest {
  focusId: number
  /** 1 完整完成，0 手动中断 */
  isCompleted: 0 | 1
}

export interface FocusVO {
  id: number
  userId: number
  taskId: number
  taskTitle: string
  startTime: LocalDateTimeString
  endTime: LocalDateTimeString | null
  durationSec: number | null
  isCompleted: 0 | 1 | null
  planMinutes: number
  /** 向上取整的剩余分钟，到 0 后不自动结束 */
  remainMinutes: number
}

export interface FocusProgress {
  totalXp: number
  level: number
  currentXp: number
  requiredXp: number
  carrySeconds: number
}

export interface FocusMyVO {
  progress?: FocusProgress
  ongoing: FocusVO | null
  todayTotalSec: number
}
