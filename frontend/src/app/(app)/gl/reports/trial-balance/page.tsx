'use client'

import * as React from 'react'
import { Download } from 'lucide-react'
import { useTrialBalance } from '@/hooks/gl/useGlReports'
import { PageHeader } from '@/components/shared/PageHeader'
import { PeriodSelector } from '@/components/shared/PeriodSelector'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableFooter,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { cn, formatNumber, formatDate } from '@/lib/utils'
import type { AccountType } from '@/types/gl.types'

const ACCOUNT_TYPE_INDENT: Record<AccountType, number> = {
  ASSET: 0,
  LIABILITY: 0,
  EQUITY: 0,
  REVENUE: 0,
  EXPENSE: 0,
}

export default function TrialBalancePage() {
  const [periodId, setPeriodId] = React.useState<number | undefined>()
  const [comparativePeriodId, setComparativePeriodId] = React.useState<number | undefined>()

  const { data, isLoading } = useTrialBalance({
    periodId,
    comparativePeriodId,
  })

  const rows = data?.rows ?? []
  const totals = data?.totals

  return (
    <div className="space-y-6">
      <PageHeader
        title="Trial Balance"
        description="View the trial balance report for a selected period"
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/accounts' },
          { label: 'Reports' },
          { label: 'Trial Balance' },
        ]}
        actions={
          <Button variant="outline" size="sm">
            <Download className="h-4 w-4" />
            Export
          </Button>
        }
      />

      {/* Filters */}
      <Card>
        <CardContent className="pt-6">
          <div className="flex flex-wrap gap-4 items-end">
            <div className="space-y-1.5">
              <label className="text-sm font-medium">Period</label>
              <PeriodSelector
                value={periodId}
                onChange={setPeriodId}
                placeholder="Select period"
                className="w-[280px]"
              />
            </div>
            <div className="space-y-1.5">
              <label className="text-sm font-medium">Comparative Period (optional)</label>
              <PeriodSelector
                value={comparativePeriodId}
                onChange={setComparativePeriodId}
                placeholder="Select comparative period"
                className="w-[280px]"
              />
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Report */}
      {!periodId ? (
        <Card>
          <CardContent className="py-12 text-center text-muted-foreground">
            Select a period to view the trial balance.
          </CardContent>
        </Card>
      ) : isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 10 }).map((_, i) => (
            <Skeleton key={i} className="h-10 w-full" />
          ))}
        </div>
      ) : (
        <Card>
          <CardHeader className="pb-3">
            <CardTitle className="text-base">
              Trial Balance — {data?.period?.name ?? ''}
              {data?.generatedAt && (
                <span className="text-xs font-normal text-muted-foreground ml-2">
                  Generated {formatDate(data.generatedAt)}
                </span>
              )}
            </CardTitle>
          </CardHeader>
          <CardContent className="p-0">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Account Code</TableHead>
                  <TableHead>Account Name</TableHead>
                  <TableHead className="text-right">Opening Dr</TableHead>
                  <TableHead className="text-right">Opening Cr</TableHead>
                  <TableHead className="text-right">Period Dr</TableHead>
                  <TableHead className="text-right">Period Cr</TableHead>
                  <TableHead className="text-right bg-muted/30">Closing Dr</TableHead>
                  <TableHead className="text-right bg-muted/30">Closing Cr</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {rows.map((row) => (
                  <TableRow key={row.accountId}>
                    <TableCell className="font-mono text-xs">{row.accountCode}</TableCell>
                    <TableCell
                      className="text-sm"
                      style={{ paddingLeft: `${(row.level - 1) * 16 + 16}px` }}
                    >
                      {row.accountName}
                    </TableCell>
                    <TableCell className="text-right tabular-nums text-sm">
                      {row.openingDebit > 0 ? formatNumber(row.openingDebit) : '—'}
                    </TableCell>
                    <TableCell className="text-right tabular-nums text-sm">
                      {row.openingCredit > 0 ? formatNumber(row.openingCredit) : '—'}
                    </TableCell>
                    <TableCell className="text-right tabular-nums text-sm">
                      {row.periodDebit > 0 ? formatNumber(row.periodDebit) : '—'}
                    </TableCell>
                    <TableCell className="text-right tabular-nums text-sm">
                      {row.periodCredit > 0 ? formatNumber(row.periodCredit) : '—'}
                    </TableCell>
                    <TableCell className="text-right tabular-nums text-sm bg-muted/30 font-medium">
                      {row.closingDebit > 0 ? formatNumber(row.closingDebit) : '—'}
                    </TableCell>
                    <TableCell className="text-right tabular-nums text-sm bg-muted/30 font-medium">
                      {row.closingCredit > 0 ? formatNumber(row.closingCredit) : '—'}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
              {totals && (
                <TableFooter>
                  <TableRow className="font-bold text-sm">
                    <TableCell colSpan={2}>TOTALS</TableCell>
                    <TableCell className="text-right tabular-nums">
                      {formatNumber(totals.openingDebit)}
                    </TableCell>
                    <TableCell className="text-right tabular-nums">
                      {formatNumber(totals.openingCredit)}
                    </TableCell>
                    <TableCell className="text-right tabular-nums">
                      {formatNumber(totals.periodDebit)}
                    </TableCell>
                    <TableCell className="text-right tabular-nums">
                      {formatNumber(totals.periodCredit)}
                    </TableCell>
                    <TableCell className={cn(
                      'text-right tabular-nums',
                      totals.closingDebit !== totals.closingCredit && 'text-destructive'
                    )}>
                      {formatNumber(totals.closingDebit)}
                    </TableCell>
                    <TableCell className={cn(
                      'text-right tabular-nums',
                      totals.closingDebit !== totals.closingCredit && 'text-destructive'
                    )}>
                      {formatNumber(totals.closingCredit)}
                    </TableCell>
                  </TableRow>
                </TableFooter>
              )}
            </Table>
          </CardContent>
        </Card>
      )}
    </div>
  )
}
