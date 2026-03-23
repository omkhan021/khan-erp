'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { Customer, CreateCustomerRequest } from '@/types/ar.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'

export const CUSTOMERS_KEY = ['ar', 'customers'] as const

export function useCustomers(params?: PaginationParams & { isActive?: boolean }) {
  return useQuery({
    queryKey: [...CUSTOMERS_KEY, params],
    queryFn: () =>
      api.get<PageResponse<Customer>>(API_ROUTES.AR_CUSTOMERS, { params }) as unknown as PageResponse<Customer>,
  })
}

export function useCustomer(id: number | undefined) {
  return useQuery({
    queryKey: [...CUSTOMERS_KEY, id],
    queryFn: () =>
      api.get<Customer>(API_ROUTES.AR_CUSTOMER(id!)) as unknown as Customer,
    enabled: !!id,
  })
}

export function useCreateCustomer() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateCustomerRequest) =>
      api.post<Customer>(API_ROUTES.AR_CUSTOMERS, data) as unknown as Customer,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CUSTOMERS_KEY })
      toast.success('Customer created successfully.')
    },
  })
}

export function useUpdateCustomer() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: Partial<CreateCustomerRequest> }) =>
      api.patch<Customer>(API_ROUTES.AR_CUSTOMER(id), data) as unknown as Customer,
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: CUSTOMERS_KEY })
      queryClient.invalidateQueries({ queryKey: [...CUSTOMERS_KEY, variables.id] })
      toast.success('Customer updated successfully.')
    },
  })
}
