import type { LocalDateTimeString, PageQuery } from './common'

export interface UserListQuery extends PageQuery {
  keyword?: string
}

export interface UserVO {
  id: number
  username: string
  nickname: string
  avatar: string | null
  /** 1 正常，0 禁用 */
  status: 0 | 1
  roles: string[]
  createTime: LocalDateTimeString
}

export interface UserStatusRequest {
  status: 0 | 1
}

export interface UserRoleRequest {
  roleId: number
}

export interface RoleVO {
  id: number
  roleCode: string
  roleName: string
  permCodes: string[]
}

export interface RoleCreateRequest {
  /** 最长 20 */
  roleCode: string
  roleName: string
}

export interface RoleUpdateRequest {
  roleName: string
}

export interface RolePermissionsRequest {
  /** 空数组表示清空 */
  permIds: number[]
}

export interface PermissionVO {
  id: number
  permCode: string
  permName: string
  /** 1 菜单，2 按钮 */
  permType: 1 | 2
}

export interface LogListQuery extends PageQuery {
  userId?: number
}

export interface OperationLogVO {
  id: number
  userId: number
  action: string
  /** 事件 JSON 字符串 */
  detail: string
  /** 后端恒为 null */
  ip: string | null
  createTime: LocalDateTimeString
}
