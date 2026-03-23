'use client'

import { useQuery } from '@tanstack/react-query'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import type { TrialBalanceReport, ProfitLossReport, BalanceSheetReport } from '@/types/gl.types'

export function useTrialBalance(params?: {
  periodId?: number
  comparativePeriodId?: number
}) {
  return useQuery({
    queryKey: ['gl', 'reports', 'trial-balance', params],
    queryFn: () =>
      api.get<TrialBalanceReport>(API_ROUTES.GL_TRIAL_BALANCE, { params }) as unknown as TrialBalanceReport,
    enabled: !!params?.periodId,
  })
}

export function useProfitLoss(params?: {
  periodId?: number
  comparativePeriodId?: number
  ytd?: boolean
}) {
  return useQuery({
    queryKey: ['gl', 'reports', 'profit-loss', params],
    queryFn: () =>
      api.get<ProfitLossReport>(API_ROUTES.GL_PROFIT_LOSS, { params }) as unknown as ProfitLossReport,
    enabled: !!params?.periodId,
  })
}

export function useBalanceSheet(params?: { asOfDate?: string }) {
  return useQuery({
    queryKey: ['gl', 'reports', 'balance-sheet', params],
    queryFn: () =>
      api.get<BalanceSheetReport>(API_ROUTES.GL_BALANCE_SHEET, { params }) as unknown as BalanceSheetReport,
    enabled: !!params?.asOfDate,
  })
}

export function useBudgetVariance(params?: { fiscalYearId?: number }) {
  return useQuery({
    queryKey: ['gl', 'reports', 'budget-variance', params],
    queryFn: () => api.get(API_ROUTES.GL_BUDGETS, { params }),
    enabled: !!params?.fiscalYearId,
  })
}
