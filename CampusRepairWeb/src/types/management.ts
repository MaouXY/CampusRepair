import type { PageResult } from '@/types/ticket'

export type NoticeTargetRole = 'ALL' | 'STUDENT' | 'WORKER' | 'ADMIN' | 'SUPER_ADMIN'

export type ProfileType = 'STUDENT' | 'TEACHER'

export interface AdminUserProfile {
  id: string
  profileNo: string
  profileType: ProfileType
  realName: string
  phone: string | null
  college: string | null
  dormBuilding: string | null
  enabled: number
  remark: string | null
  createdAt: string
  updatedAt: string
}

export interface AdminUserProfileRequest {
  profileNo: string
  profileType: ProfileType
  realName: string
  phone: string
  college: string
  dormBuilding: string
  enabled: number
  remark: string
}

export interface AdminCategory {
  id: string
  name: string
  sortOrder: number
  enabled: number
  createdAt: string
  updatedAt: string
}

export interface AdminCategoryRequest {
  name: string
  sortOrder: number
  enabled: number
}

export interface AdminLocation {
  id: string
  parentId: string | null
  name: string
  sortOrder: number
  enabled: number
  createdAt: string
  updatedAt: string
}

export interface AdminLocationRequest {
  parentId: string | null
  name: string
  sortOrder: number
  enabled: number
}

export interface AdminWorker {
  id: string
  username: string
  realName: string
  phone: string | null
  enabled: number
  departmentName: string
  workTypes: string[]
  dutyAreas: string[]
  skillTags: string[]
  dispatchEnabled: number
  maxActiveOrders: number
  createdAt: string
  updatedAt: string
}

export interface AdminWorkerRequest {
  username: string
  password?: string
  realName: string
  phone?: string
  enabled: number
  departmentName: string
  workTypes: string[]
  dutyAreas: string[]
  skillTags: string[]
  dispatchEnabled: number
  maxActiveOrders: number
}

export type NoticeStatus = 'DISABLED' | 'NOT_STARTED' | 'ACTIVE' | 'EXPIRED'

export interface Notice {
  id: string
  title: string
  content: string
  targetRole: NoticeTargetRole
  published: number
  sortOrder: number
  effectiveAt: string | null
  expireAt: string | null
  status: NoticeStatus
  createdBy: string
  createdAt: string
  updatedAt: string
}

export interface NoticeRequest {
  title: string
  content: string
  targetRole: NoticeTargetRole
  published: number
  sortOrder: number
  effectiveAt: string | null
  expireAt: string | null
}

export type ManagementPage<T> = PageResult<T>
