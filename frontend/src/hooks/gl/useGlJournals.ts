'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { GlJournal, CreateGlJournalRequest } from '@/types/gl.types'
import type { PageResponse, PaginationParams } from '@/types/api.types'
import type { JournalStatus } from '@/types/common.types'

export const GL_JOURNALS_KEY = ['gl', 'journals'] as const

interface JournalFilters extends PaginationParams {
  type?: string
  status?: JournalStatus
  fromDate?: string
  toDate?: string
  periodId?: number
}

export function useJournals(params?: JournalFilters) {
  return useQuery({
    queryKey: [...GL_JOURNALS_KEY, params],
    queryFn: () =>
      api.get<PageResponse<GlJournal>>(API_ROUTES.GL_JOURNALS, { params }) as unknown as PageResponse<GlJournal>,
  })
}

export function useJournal(id: number | undefined) {
  return useQuery({
    queryKey: [...GL_JOURNALS_KEY, id],
    queryFn: () =>
      api.get<GlJournal>(API_ROUTES.GL_JOURNAL(id!)) as unknown as GlJournal,
    enabled: !!id,
  })
}

export function useCreateJournal() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateGlJournalRequest) =>
      api.post<GlJournal>(API_ROUTES.GL_JOURNALS, data) as unknown as GlJournal,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: GL_JOURNALS_KEY })
      toast.success('Journal entry created successfully.')
    },
  })
}

export function usePostJournal() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) =>
      api.post<GlJournal>(API_ROUTES.GL_JOURNAL_POST(id)) as unknown as GlJournal,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: GL_JOURNALS_KEY })
      queryClient.invalidateQueries({ queryKey: [...GL_JOURNALS_KEY, id] })
      toast.success('Journal posted successfully.')
    },
  })
}

export function useApproveJournal() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) =>
      api.post<GlJournal>(API_ROUTES.GL_JOURNAL_APPROVE(id)) as unknown as GlJournal,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: GL_JOURNALS_KEY })
      queryClient.invalidateQueries({ queryKey: [...GL_JOURNALS_KEY, id] })
      toast.success('Journal approved successfully.')
    },
  })
}

export function useReverseJournal() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, date, description }: { id: number; date: string; description?: string }) =>
      api.post<GlJournal>(API_ROUTES.GL_JOURNAL_REVERSE(id), { date, description }) as unknown as GlJournal,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: GL_JOURNALS_KEY })
      toast.success('Reversal journal created successfully.')
    },
  })
}

export function useVoidJournal() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) =>
      api.post<GlJournal>(API_ROUTES.GL_JOURNAL_VOID(id)) as unknown as GlJournal,
    onSuccess: (_, id) => {
      queryClient.invalidateQueries({ queryKey: GL_JOURNALS_KEY })
      queryClient.invalidateQueries({ queryKey: [...GL_JOURNALS_KEY, id] })
      toast.success('Journal voided successfully.')
    },
  })
}
