import type { LocalDateTimeString, PageQuery } from './common'

export type TaskStatus = 'TODO' | 'DOING' | 'DONE'
/** 1 低，2 中，3 高 */
export type TaskPriority = 1 | 2 | 3

/** 创建与修改共用，修改是全量覆盖；description、dueTime 传 null 表示清空 */
export interface TaskRequest {
  projectId: number
  title: string
  description?: string | null
  assigneeId: number
  priority: TaskPriority
  dueTime?: LocalDateTimeString | null
}

export interface TaskStatusRequest {
  status: TaskStatus
}

export interface TaskListQuery extends PageQuery {
  /** 必填 */
  projectId: number
  mine?: boolean
  status?: TaskStatus
}

export interface TaskVO {
  id: number
  projectId: number
  title: string
  description: string | null
  assigneeId: number
  creatorId: number
  status: TaskStatus
  priority: TaskPriority
  dueTime: LocalDateTimeString | null
  doneTime: LocalDateTimeString | null
}

/** `GET /api/tasks/mine` 的返回项：任务加所属项目与团队名称（后端新增） */
export interface MyTaskVO extends TaskVO {
  projectName: string
  teamId: number
  teamName: string
}

export interface MyTaskListQuery extends PageQuery {
  status?: TaskStatus
}

export const TASK_STATUS_LABEL: Record<TaskStatus, string> = {
  TODO: '待办',
  DOING: '进行中',
  DONE: '已完成',
}

export const PRIORITY_LABEL: Record<TaskPriority, string> = { 1: '低', 2: '中', 3: '高' }

/** 允许的状态流转：TODO→DOING，DOING→TODO，DOING→DONE；DONE 是终态 */
export const TASK_TRANSITIONS: Record<TaskStatus, TaskStatus[]> = {
  TODO: ['DOING'],
  DOING: ['TODO', 'DONE'],
  DONE: [],
}
