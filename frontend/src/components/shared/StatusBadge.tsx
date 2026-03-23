import * as React from 'react'
import { cn } from '@/lib/utils'
import { STATUS_COLORS } from '@/lib/constants'

type StatusKey = keyof typeof STATUS_COLORS

interface StatusBadgeProps {
  status: string
  className?: string
}

const STATUS_LABELS: Record<string, string> = {
  DRAFT: 'Draft',
  SUBMITTED: 'Submitted',
  APPROVED: 'Approved',
  POSTED: 'Posted',
  PAID: 'Paid',
  CANCELLED: 'Cancelled',
  REVERSED: 'Reversed',
  PARTIALLY_PAID: 'Partial',
}

export function StatusBadge({ status, className }: StatusBadgeProps) {
  const colorClass = STATUS_COLORS[status as StatusKey] ?? 'bg-gray-100 text-gray-700 border-gray-200'
  const label = STATUS_LABELS[status] ?? status

  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold',
        colorClass,
        className
      )}
    >
      {label}
    </span>
  )
}
