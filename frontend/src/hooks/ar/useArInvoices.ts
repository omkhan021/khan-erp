'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { ArInvoice, CreateArInvoiceRequest } from '@/types/ar.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'
import type { InvoiceStatus } from '@/types/common.types'

export const AR_INVOICES_KEY = ['ar', 'invoices'] as const

interface ArInvoiceFilters extends PaginationParams {
  customerId?: number
  status?: InvoiceStatus
  fromDate?: string
  toDate?: string
  periodId?: number
}

export function useArInvoices(params?: ArInvoiceFilters) {
  return useQuery({
    queryKey: [...AR_INVOICES_KEY, params],
    queryFn: () =>
      api.get<PageResponse<ArInvoice>>(API_ROUTES.AR_INVOICES, { params }) as unknown as PageResponse<ArInvoice>,
  })
}

export function useArInvoice(id: number | undefined) {
  return useQuery({
    queryKey: [...AR_INVOICES_KEY, id],
    queryFn: () =>
      api.get<ArInvoice>(API_ROUTES.AR_INVOICE(id!)) as unknown as ArInvoice,
    enabled: !!id,
  })
}

export function useCreateArInvoice() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateArInvoiceRequest) =>
      api.post<ArInvoice>(API_ROUTES.AR_INVOICES, data) as unknown as ArInvoice,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: AR_INVOICES_KEY })
      toast.success('Invoice created successfully.')
    },
  })
}

export function useApproveArInvoice() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) =>
      api.post<ArInvoice>(API_ROUTES.AR_INVOICE_APPROVE(id)) as unknown as ArInvoice,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: AR_INVOICES_KEY })
      queryClient.invalidateQueries({ queryKey: [...AR_INVOICES_KEY, id] })
      toast.success('Invoice approved successfully.')
    },
  })
}

export function usePostArInvoice() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) =>
      api.post<ArInvoice>(API_ROUTES.AR_INVOICE_POST(id)) as unknown as ArInvoice,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: AR_INVOICES_KEY })
      queryClient.invalidateQueries({ queryKey: [...AR_INVOICES_KEY, id] })
      toast.success('Invoice posted successfully.')
    },
  })
}
