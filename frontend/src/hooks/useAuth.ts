'use client'

import { useRouter } from 'next/navigation'
import { useAuthStore } from '@/stores/auth.store'
import type { LoginRequest } from '@/types/auth.types'

export function useAuth() {
  const router = useRouter()
  const { user, token, isAuthenticated, isLoading, login, logout, hasPermission, hasRole } =
    useAuthStore()

  const handleLogin = async (credentials: LoginRequest) => {
    await login(credentials)
    router.push('/dashboard')
  }

  const handleLogout = () => {
    logout()
    router.push('/login')
  }

  return {
    user,
    token,
    isAuthenticated,
    isLoading,
    login: handleLogin,
    logout: handleLogout,
    hasPermission,
    hasRole,
  }
}
