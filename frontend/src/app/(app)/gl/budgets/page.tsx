'use client'

import * as React from 'react'
import { useQuery } from '@tanstack/react-query'
import { Plus, TrendingUp, TrendingDown } from 'lucide-react'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import { PageHeader } from '@/components/shared/PageHeader'
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { Badge } from '@/components/ui/badge'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { cn, formatNumber } from '@/lib/utils'
import type { Budget } from '@/types/gl.types'

export default function BudgetsPage() {
  const { data, isLoading } = useQuery({
    queryKey: ['gl', 'budgets'],
    queryFn: () => api.get<Budget[]>(API_ROUTES.GL_BUDGETS) as unknown as Budget[],
  })

  const budgets = Array.isArray(data) ? data : []

  return (
    <div className="space-y-6">
      <PageHeader
        title="Budgets"
        description="Manage budget allocations and track variances"
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/accounts' },
          { label: 'Budgets' },
        ]}
        actions={
          <Button size="sm">
            <Plus className="h-4 w-4" />
            New Budget
          </Button>
        }
      />

      {isLoading ? (
        <div className="space-y-4">
          {Array.from({ length: 3 }).map((_, i) => (
            <Skeleton key={i} className="h-48 w-full" />
          ))}
        </div>
      ) : budgets.length === 0 ? (
        <Card>
          <CardContent className="py-12 text-center text-muted-foreground">
            No budgets found. Create your first budget to track financial performance.
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-4">
          {budgets.map((budget) => (
            <Card key={budget.id}>
              <CardHeader className="pb-3">
                <div className="flex items-center justify-between">
                  <div>
                    <CardTitle className="text-base">{budget.name}</CardTitle>
                    <CardDescription>
                      {budget.account.code} — {budget.account.name}
                    </CardDescription>
                  </div>
                  <div className="flex items-center gap-4 text-sm">
                    <div>
                      <span className="text-muted-foreground">Budget: </span>
                      <span className="font-semibold">{formatNumber(budget.totalBudget)}</span>
                    </div>
                    <div>
                      <span className="text-muted-foreground">Actual: </span>
                      <span className="font-semibold">{formatNumber(budget.totalActual)}</span>
                    </div>
                    <div className="flex items-center gap-1">
                      {budget.totalVariance >= 0 ? (
                        <TrendingUp className="h-4 w-4 text-green-600" />
                      ) : (
                        <TrendingDown className="h-4 w-4 text-red-600" />
                      )}
                      <span className={cn(
                        'font-semibold',
                        budget.totalVariance >= 0 ? 'text-green-600' : 'text-red-600'
                      )}>
                        {formatNumber(Math.abs(budget.totalVariance))}
                      </span>
                    </div>
                  </div>
                </div>
              </CardHeader>
              <CardContent className="p-0">
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead className="text-right">Budget</TableHead>
                      <TableHead className="text-right">Actual</TableHead>
                      <TableHead className="text-right">Variance</TableHead>
                      <TableHead className="text-right">Variance %</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {budget.periods.map((period) => (
                      <TableRow key={period.period.id}>
                        <TableCell className="text-sm">{period.period.name}</TableCell>
                        <TableCell className="text-right tabular-nums text-sm">
                          {formatNumber(period.budgetAmount)}
                        </TableCell>
                        <TableCell className="text-right tabular-nums text-sm">
                          {formatNumber(period.actualAmount)}
                        </TableCell>
                        <TableCell className={cn(
                          'text-right tabular-nums text-sm font-medium',
                          period.variance >= 0 ? 'text-green-600' : 'text-red-600'
                        )}>
                          {period.variance >= 0 ? '+' : ''}{formatNumber(period.variance)}
                        </TableCell>
                        <TableCell className="text-right tabular-nums text-sm">
                          <Badge
                            variant={Math.abs(period.variancePercent) <= 5 ? 'success' : Math.abs(period.variancePercent) <= 10 ? 'warning' : 'destructive'}
                          >
                            {period.variancePercent.toFixed(1)}%
                          </Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}
