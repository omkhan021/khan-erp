'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { Supplier, CreateSupplierRequest } from '@/types/ap.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'

export const SUPPLIERS_KEY = ['ap', 'suppliers'] as const

export function useSuppliers(params?: PaginationParams & { isActive?: boolean }) {
  return useQuery({
    queryKey: [...SUPPLIERS_KEY, params],
    queryFn: () =>
      api.get<PageResponse<Supplier>>(API_ROUTES.AP_SUPPLIERS, { params }) as unknown as PageResponse<Supplier>,
  })
}

export function useSupplier(id: number | undefined) {
  return useQuery({
    queryKey: [...SUPPLIERS_KEY, id],
    queryFn: () =>
      api.get<Supplier>(API_ROUTES.AP_SUPPLIER(id!)) as unknown as Supplier,
    enabled: !!id,
  })
}

export function useCreateSupplier() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateSupplierRequest) =>
      api.post<Supplier>(API_ROUTES.AP_SUPPLIERS, data) as unknown as Supplier,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: SUPPLIERS_KEY })
      toast.success('Supplier created successfully.')
    },
  })
}

export function useUpdateSupplier() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: Partial<CreateSupplierRequest> }) =>
      api.patch<Supplier>(API_ROUTES.AP_SUPPLIER(id), data) as unknown as Supplier,
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: SUPPLIERS_KEY })
      queryClient.invalidateQueries({ queryKey: [...SUPPLIERS_KEY, variables.id] })
      toast.success('Supplier updated successfully.')
    },
  })
}
