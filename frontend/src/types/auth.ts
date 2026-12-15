export interface RegisterRequest {
  username: string
  password: string
  nickname: string
}

export interface LoginRequest {
  username: string
  password: string
}

export interface PasswordRequest {
  oldPassword: string
  /** 6–72 位 */
  newPassword: string
}

export interface LoginVO {
  token: string
  userId: number
  username: string
  nickname: string
  roles: string[]
}

export interface AuthInfoVO {
  userId: number
  username: string
  nickname: string
  avatar: string | null
  roles: string[]
  /** 普通用户为空数组，只有 ADMIN 角色绑定了权限码 */
  permCodes: string[]
}

/** 实际被后端强制校验的三个权限码 */
export const ENFORCED_PERMS = {
  userManage: 'user:manage',
  roleManage: 'role:manage',
  logView: 'log:view',
} as const
