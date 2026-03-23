export interface Permission {
  id: number
  name: string
  codename: string
  module: string
}

export interface Role {
  id: number
  name: string
  permissions: Permission[]
}

export interface User {
  id: number
  username: string
  email: string
  firstName: string
  lastName: string
  fullName: string
  isActive: boolean
  isSuperuser: boolean
  roles: Role[]
  permissions: string[]
  lastLogin: string | null
  createdAt: string
}

export interface LoginRequest {
  username: string
  password: string
  rememberMe?: boolean
}

export interface LoginResponse {
  access: string
  refresh: string
  user: User
}

export interface RefreshRequest {
  refresh: string
}

export interface RefreshResponse {
  access: string
}
