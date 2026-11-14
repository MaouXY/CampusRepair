export type UserRole = 'STUDENT' | 'WORKER' | 'ADMIN' | 'SUPER_ADMIN'

/** 管理员序列（一级/二级），用于菜单与路由的角色判断 */
export function isAdminRole(role: string | null | undefined): boolean {
  return role === 'ADMIN' || role === 'SUPER_ADMIN'
}

export interface LoginForm {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  expiresIn: number
  userId: string
  username: string
  role: UserRole
  displayName: string
}

export interface CurrentUserResponse {
  userId: string
  username: string
  role: UserRole
  displayName: string
}
