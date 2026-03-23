import * as React from 'react'
import { cn } from '@/lib/utils'
import { formatCurrency, formatNumber } from '@/lib/utils'

interface AmountDisplayProps {
  amount: number | null | undefined
  currency?: string
  className?: string
  colorize?: boolean
  decimalPlaces?: number
  showCurrency?: boolean
}

export function AmountDisplay({
  amount,
  currency = 'PKR',
  className,
  colorize = true,
  decimalPlaces = 2,
  showCurrency = true,
}: AmountDisplayProps) {
  if (amount === null || amount === undefined) {
    return <span className={cn('tabular-nums', className)}>—</span>
  }

  const formatted = showCurrency
    ? formatCurrency(amount, currency, decimalPlaces)
    : formatNumber(amount, decimalPlaces)

  return (
    <span
      className={cn(
        'tabular-nums',
        colorize && amount < 0 && 'text-red-600 dark:text-red-400',
        colorize && amount > 0 && 'text-foreground',
        className
      )}
    >
      {formatted}
    </span>
  )
}
