'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { ApInvoice, CreateApInvoiceRequest } from '@/types/ap.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'
import type { InvoiceStatus } from '@/types/common.types'

export const AP_INVOICES_KEY = ['ap', 'invoices'] as const

interface ApInvoiceFilters extends PaginationParams {
  supplierId?: number
  status?: InvoiceStatus
  fromDate?: string
  toDate?: string
  periodId?: number
}

export function useApInvoices(params?: ApInvoiceFilters) {
  return useQuery({
    queryKey: [...AP_INVOICES_KEY, params],
    queryFn: () =>
      api.get<PageResponse<ApInvoice>>(API_ROUTES.AP_INVOICES, { params }) as unknown as PageResponse<ApInvoice>,
  })
}

export function useApInvoice(id: number | undefined) {
  return useQuery({
    queryKey: [...AP_INVOICES_KEY, id],
    queryFn: () =>
      api.get<ApInvoice>(API_ROUTES.AP_INVOICE(id!)) as unknown as ApInvoice,
    enabled: !!id,
  })
}

export function useCreateApInvoice() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateApInvoiceRequest) =>
      api.post<ApInvoice>(API_ROUTES.AP_INVOICES, data) as unknown as ApInvoice,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: AP_INVOICES_KEY })
      toast.success('Invoice created successfully.')
    },
  })
}

export function useApproveApInvoice() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) =>
      api.post<ApInvoice>(API_ROUTES.AP_INVOICE_APPROVE(id)) as unknown as ApInvoice,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: AP_INVOICES_KEY })
      queryClient.invalidateQueries({ queryKey: [...AP_INVOICES_KEY, id] })
      toast.success('Invoice approved successfully.')
    },
  })
}

export function usePostApInvoice() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) =>
      api.post<ApInvoice>(API_ROUTES.AP_INVOICE_POST(id)) as unknown as ApInvoice,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: AP_INVOICES_KEY })
      queryClient.invalidateQueries({ queryKey: [...AP_INVOICES_KEY, id] })
      toast.success('Invoice posted successfully.')
    },
  })
}
