'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { GlAccount, CreateGlAccountRequest, UpdateGlAccountRequest } from '@/types/gl.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'

export const GL_ACCOUNTS_KEY = ['gl', 'accounts'] as const

export function useAccounts(params?: PaginationParams & { accountType?: string; isActive?: boolean }) {
  return useQuery({
    queryKey: [...GL_ACCOUNTS_KEY, params],
    queryFn: () =>
      api.get<PageResponse<GlAccount>>(API_ROUTES.GL_ACCOUNTS, { params }) as unknown as PageResponse<GlAccount>,
  })
}

export function useAccount(id: number | undefined) {
  return useQuery({
    queryKey: [...GL_ACCOUNTS_KEY, id],
    queryFn: () =>
      api.get<GlAccount>(API_ROUTES.GL_ACCOUNT(id!)) as unknown as GlAccount,
    enabled: !!id,
  })
}

export function useCreateAccount() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateGlAccountRequest) =>
      api.post<GlAccount>(API_ROUTES.GL_ACCOUNTS, data) as unknown as GlAccount,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: GL_ACCOUNTS_KEY })
      toast.success('Account created successfully.')
    },
  })
}

export function useUpdateAccount() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateGlAccountRequest }) =>
      api.patch<GlAccount>(API_ROUTES.GL_ACCOUNT(id), data) as unknown as GlAccount,
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: GL_ACCOUNTS_KEY })
      queryClient.invalidateQueries({ queryKey: [...GL_ACCOUNTS_KEY, variables.id] })
      toast.success('Account updated successfully.')
    },
  })
}
