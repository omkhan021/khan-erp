'use client'

import * as React from 'react'
import { useQuery } from '@tanstack/react-query'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import { formatDate } from '@/lib/utils'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { FiscalPeriod } from '@/types/common.types'

interface PeriodSelectorProps {
  value?: number | string
  onChange?: (value: number) => void
  placeholder?: string
  disabled?: boolean
  className?: string
}

export function PeriodSelector({
  value,
  onChange,
  placeholder = 'Select period',
  disabled,
  className,
}: PeriodSelectorProps) {
  const { data, isLoading } = useQuery({
    queryKey: ['fiscal-periods'],
    queryFn: () => api.get<FiscalPeriod[]>(API_ROUTES.FISCAL_PERIODS) as unknown as FiscalPeriod[],
  })

  const periods = Array.isArray(data) ? data : (data as unknown as { data: FiscalPeriod[] })?.data ?? []

  return (
    <Select
      value={value ? String(value) : undefined}
      onValueChange={(v) => onChange?.(Number(v))}
      disabled={disabled || isLoading}
    >
      <SelectTrigger className={className}>
        <SelectValue placeholder={isLoading ? 'Loading...' : placeholder} />
      </SelectTrigger>
      <SelectContent>
        {periods.map((period) => (
          <SelectItem key={period.id} value={String(period.id)}>
            {period.name} ({formatDate(period.startDate, 'MMM yyyy')} – {formatDate(period.endDate, 'MMM yyyy')})
            {period.isCurrent && ' [Current]'}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  )
}
