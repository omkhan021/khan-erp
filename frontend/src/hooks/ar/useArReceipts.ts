'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { ArReceipt, CreateArReceiptRequest } from '@/types/ar.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'

export const AR_RECEIPTS_KEY = ['ar', 'receipts'] as const

export function useArReceipts(params?: PaginationParams & { customerId?: number }) {
  return useQuery({
    queryKey: [...AR_RECEIPTS_KEY, params],
    queryFn: () =>
      api.get<PageResponse<ArReceipt>>(API_ROUTES.AR_RECEIPTS, { params }) as unknown as PageResponse<ArReceipt>,
  })
}

export function useArReceipt(id: number | undefined) {
  return useQuery({
    queryKey: [...AR_RECEIPTS_KEY, id],
    queryFn: () =>
      api.get<ArReceipt>(API_ROUTES.AR_RECEIPT(id!)) as unknown as ArReceipt,
    enabled: !!id,
  })
}

export function useCreateArReceipt() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateArReceiptRequest) =>
      api.post<ArReceipt>(API_ROUTES.AR_RECEIPTS, data) as unknown as ArReceipt,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: AR_RECEIPTS_KEY })
      toast.success('Receipt recorded successfully.')
    },
  })
}
