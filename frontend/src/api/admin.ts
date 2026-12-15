import { http } from '@/utils/http'
import type {
  LogListQuery,
  OperationLogVO,
  PageResult,
  PermissionVO,
  RoleCreateRequest,
  RolePermissionsRequest,
  RoleUpdateRequest,
  RoleVO,
  UserListQuery,
  UserRoleRequest,
  UserStatusRequest,
  UserVO,
} from '@/types'

/** 需要权限码 user:manage */
export const userApi = {
  page: (query: UserListQuery, silent = false) => http.get<PageResult<UserVO>>('/users', query, { silent }),
  updateStatus: (id: number, body: UserStatusRequest) => http.put<null>(`/users/${id}/status`, body),
  updateRole: (id: number, body: UserRoleRequest) => http.put<null>(`/users/${id}/role`, body),
}

/** 需要权限码 role:manage */
export const roleApi = {
  list: (silent = false) => http.get<RoleVO[]>('/roles', undefined, { silent }),
  create: (body: RoleCreateRequest) => http.post<RoleVO>('/roles', body),
  update: (id: number, body: RoleUpdateRequest) => http.put<RoleVO>(`/roles/${id}`, body),
  rebindPermissions: (id: number, body: RolePermissionsRequest) =>
    http.put<null>(`/roles/${id}/permissions`, body),
  permissions: (silent = false) => http.get<PermissionVO[]>('/permissions', undefined, { silent }),
}

/** 需要权限码 log:view */
export const logApi = {
  page: (query: LogListQuery, silent = false) => http.get<PageResult<OperationLogVO>>('/logs', query, { silent }),
}
