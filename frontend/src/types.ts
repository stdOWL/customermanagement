export type Role = 'USER' | 'ADMIN'

export interface LoginResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  username: string
  role: Role
}

export interface MeResponse {
  username: string
  roles: string[]
}

export interface Customer {
  id: string
  firstName: string
  lastName: string
  email: string
  phone: string | null
  createdBy: string | null
  lastModifiedBy: string | null
  createdAt: string | null
  updatedAt: string | null
}

export interface CustomerRequest {
  firstName: string
  lastName: string
  email: string
  phone?: string | null
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
