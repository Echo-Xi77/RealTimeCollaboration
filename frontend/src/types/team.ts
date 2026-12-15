import type { LocalDateTimeString } from './common'

export type TeamLevel = 'OWNER' | 'MANAGER' | 'MEMBER'

export interface TeamCreateRequest {
  teamName: string
}

export interface TeamUpdateRequest {
  teamName: string
}

export interface JoinTeamRequest {
  /** 6 位数字 */
  inviteCode: string
}

export interface MemberLevelRequest {
  /** 不能设为 OWNER，转让所有权用 transfer */
  level: 'MANAGER' | 'MEMBER'
}

export interface TeamTransferRequest {
  userId: number
}

export interface TeamVO {
  id: number
  teamName: string
  ownerId: number
  level: TeamLevel
  /** 仅创建、重置时返回 */
  inviteCode: string | null
}

export interface TeamSummaryVO {
  id: number
  teamName: string
  ownerId: number
  level: TeamLevel
  /** 仅当前用户是 OWNER 时有值 */
  inviteCode: string | null
}

export interface TeamMemberVO {
  userId: number
  username: string
  nickname: string
  level: TeamLevel
  joinTime: LocalDateTimeString
  online: boolean
}

export const LEVEL_LABEL: Record<TeamLevel, string> = {
  OWNER: '所有者',
  MANAGER: '管理员',
  MEMBER: '成员',
}

/** 数值越大职务越高，后端列表按字符串排序，前端需要自己排 */
export const LEVEL_RANK: Record<TeamLevel, number> = { OWNER: 3, MANAGER: 2, MEMBER: 1 }

/** 能管理项目与任务的职务 */
export const isManagerLevel = (level: TeamLevel | null | undefined): boolean =>
  level === 'OWNER' || level === 'MANAGER'
