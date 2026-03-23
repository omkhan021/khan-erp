'use client'

import { create } from 'zustand'
import { persist, createJSONStorage } from 'zustand/middleware'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { User, LoginRequest, LoginResponse, RefreshResponse } from '@/types/auth.types'

interface AuthState {
  token: string | null
  refreshToken: string | null
  user: User | null
  isAuthenticated: boolean
  isLoading: boolean
  login: (credentials: LoginRequest) => Promise<void>
  logout: () => void
  refreshAuth: () => Promise<void>
  setUser: (user: User) => void
  hasPermission: (permission: string) => boolean
  hasRole: (role: string) => boolean
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      token: null,
      refreshToken: null,
      user: null,
      isAuthenticated: false,
      isLoading: false,

      login: async (credentials: LoginRequest) => {
        set({ isLoading: true })
        try {
          const response = await api.post<LoginResponse>(API_ROUTES.AUTH_LOGIN, credentials) as unknown as LoginResponse
          set({
            token: response.access,
            refreshToken: response.refresh,
            user: response.user,
            isAuthenticated: true,
            isLoading: false,
          })
        } catch (error) {
          set({ isLoading: false })
          throw error
        }
      },

      logout: () => {
        const refreshToken = get().refreshToken
        if (refreshToken) {
          api.post(API_ROUTES.AUTH_LOGOUT, { refresh: refreshToken }).catch(() => {
            // Ignore logout errors
          })
        }
        set({
          token: null,
          refreshToken: null,
          user: null,
          isAuthenticated: false,
          isLoading: false,
        })
      },

      refreshAuth: async () => {
        const currentRefreshToken = get().refreshToken
        if (!currentRefreshToken) throw new Error('No refresh token')

        const response = await api.post<RefreshResponse>(
          API_ROUTES.AUTH_REFRESH,
          { refresh: currentRefreshToken }
        ) as unknown as RefreshResponse

        set({ token: response.access })
      },

      setUser: (user: User) => set({ user }),

      hasPermission: (permission: string) => {
        const { user } = get()
        if (!user) return false
        if (user.isSuperuser) return true
        return user.permissions.includes(permission)
      },

      hasRole: (role: string) => {
        const { user } = get()
        if (!user) return false
        if (user.isSuperuser) return true
        return user.roles.some((r) => r.name === role)
      },
    }),
    {
      name: 'erp-auth',
      storage: createJSONStorage(() => localStorage),
      partialize: (state) => ({
        token: state.token,
        refreshToken: state.refreshToken,
        user: state.user,
        isAuthenticated: state.isAuthenticated,
      }),
    }
  )
)
