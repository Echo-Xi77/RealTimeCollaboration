import type { LocalDateString } from './common'
import type { TeamLevel } from './team'

export interface TeamStatsQuery {
  teamId: number
  /** 默认最近 7 天 */
  dateFrom?: LocalDateString
  dateTo?: LocalDateString
}

export interface DailyTrendVO {
  date: LocalDateString
  taskDone: number
}

export interface MemberTaskVO {
  userId: number
  nickname: string
  total: number
  done: number
}

export interface TeamStatsVO {
  completionTrend: DailyTrendVO[]
  totalTasks: number
  doneTasks: number
  /** 百分数 0–100，保留 2 位小数 */
  completionRate: number
  overdueTasks: number
  memberTaskDistribution: MemberTaskVO[]
}

export interface LeaderboardVO {
  userId: number
  nickname: string
  focusSec: number
}

export interface OnlineMemberVO {
  userId: number
  nickname: string
  level: TeamLevel
  online: boolean
  /** 在本团队专注的任务标题，否则为 null */
  taskTitle: string | null
  remainMinutes: number
}
