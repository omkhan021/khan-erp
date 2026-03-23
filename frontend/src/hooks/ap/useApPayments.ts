'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { ApPayment, CreateApPaymentRequest } from '@/types/ap.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'

export const AP_PAYMENTS_KEY = ['ap', 'payments'] as const

export function useApPayments(params?: PaginationParams & { supplierId?: number }) {
  return useQuery({
    queryKey: [...AP_PAYMENTS_KEY, params],
    queryFn: () =>
      api.get<PageResponse<ApPayment>>(API_ROUTES.AP_PAYMENTS, { params }) as unknown as PageResponse<ApPayment>,
  })
}

export function useApPayment(id: number | undefined) {
  return useQuery({
    queryKey: [...AP_PAYMENTS_KEY, id],
    queryFn: () =>
      api.get<ApPayment>(API_ROUTES.AP_PAYMENT(id!)) as unknown as ApPayment,
    enabled: !!id,
  })
}

export function useCreateApPayment() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateApPaymentRequest) =>
      api.post<ApPayment>(API_ROUTES.AP_PAYMENTS, data) as unknown as ApPayment,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: AP_PAYMENTS_KEY })
      toast.success('Payment recorded successfully.')
    },
  })
}
