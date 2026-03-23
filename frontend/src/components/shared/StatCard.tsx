import * as React from 'react'
import { TrendingUp, TrendingDown } from 'lucide-react'
import { cn } from '@/lib/utils'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'

interface StatCardProps {
  title: string
  value: string | number
  description?: string
  icon?: React.ComponentType<{ className?: string }>
  trend?: number
  trendLabel?: string
  variant?: 'default' | 'blue' | 'green' | 'red' | 'yellow' | 'purple'
  isLoading?: boolean
  className?: string
}

const variantStyles = {
  default: {
    icon: 'bg-gray-100 text-gray-600 dark:bg-gray-800 dark:text-gray-400',
    value: 'text-foreground',
  },
  blue: {
    icon: 'bg-blue-100 text-blue-600 dark:bg-blue-900 dark:text-blue-400',
    value: 'text-blue-600 dark:text-blue-400',
  },
  green: {
    icon: 'bg-green-100 text-green-600 dark:bg-green-900 dark:text-green-400',
    value: 'text-green-600 dark:text-green-400',
  },
  red: {
    icon: 'bg-red-100 text-red-600 dark:bg-red-900 dark:text-red-400',
    value: 'text-red-600 dark:text-red-400',
  },
  yellow: {
    icon: 'bg-yellow-100 text-yellow-600 dark:bg-yellow-900 dark:text-yellow-400',
    value: 'text-yellow-600 dark:text-yellow-400',
  },
  purple: {
    icon: 'bg-purple-100 text-purple-600 dark:bg-purple-900 dark:text-purple-400',
    value: 'text-purple-600 dark:text-purple-400',
  },
}

export function StatCard({
  title,
  value,
  description,
  icon: Icon,
  trend,
  trendLabel,
  variant = 'default',
  isLoading,
  className,
}: StatCardProps) {
  const styles = variantStyles[variant]

  if (isLoading) {
    return (
      <Card className={className}>
        <CardContent className="p-6">
          <div className="flex items-center justify-between mb-3">
            <Skeleton className="h-4 w-24" />
            <Skeleton className="h-10 w-10 rounded-lg" />
          </div>
          <Skeleton className="h-8 w-32 mb-2" />
          <Skeleton className="h-3 w-20" />
        </CardContent>
      </Card>
    )
  }

  return (
    <Card className={cn('hover:shadow-md transition-shadow', className)}>
      <CardContent className="p-6">
        <div className="flex items-center justify-between mb-3">
          <p className="text-sm font-medium text-muted-foreground">{title}</p>
          {Icon && (
            <div className={cn('flex h-10 w-10 items-center justify-center rounded-lg', styles.icon)}>
              <Icon className="h-5 w-5" />
            </div>
          )}
        </div>
        <div className={cn('text-2xl font-bold', styles.value)}>
          {value}
        </div>
        <div className="mt-2 flex items-center gap-2">
          {trend !== undefined && (
            <div
              className={cn(
                'flex items-center gap-0.5 text-xs font-medium',
                trend >= 0 ? 'text-green-600' : 'text-red-600'
              )}
            >
              {trend >= 0 ? (
                <TrendingUp className="h-3 w-3" />
              ) : (
                <TrendingDown className="h-3 w-3" />
              )}
              {Math.abs(trend)}%
            </div>
          )}
          {description && (
            <p className="text-xs text-muted-foreground">{description}</p>
          )}
          {trendLabel && (
            <p className="text-xs text-muted-foreground">{trendLabel}</p>
          )}
        </div>
      </CardContent>
    </Card>
  )
}
