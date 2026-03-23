'use client'

import * as React from 'react'
import { Download } from 'lucide-react'
import { useProfitLoss } from '@/hooks/gl/useGlReports'
import { PageHeader } from '@/components/shared/PageHeader'
import { PeriodSelector } from '@/components/shared/PeriodSelector'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { Switch } from '@/components/ui/switch'
import { Label } from '@/components/ui/label'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { cn, formatNumber } from '@/lib/utils'

export default function ProfitLossPage() {
  const [periodId, setPeriodId] = React.useState<number | undefined>()
  const [comparativePeriodId, setComparativePeriodId] = React.useState<number | undefined>()
  const [ytd, setYtd] = React.useState(false)

  const { data, isLoading } = useProfitLoss({ periodId, comparativePeriodId, ytd })

  return (
    <div className="space-y-6">
      <PageHeader
        title="Profit & Loss Statement"
        description="Income and expense summary for a selected period"
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/accounts' },
          { label: 'Reports' },
          { label: 'Profit & Loss' },
        ]}
        actions={
          <Button variant="outline" size="sm">
            <Download className="h-4 w-4" />
            Export
          </Button>
        }
      />

      <Card>
        <CardContent className="pt-6">
          <div className="flex flex-wrap gap-4 items-end">
            <div className="space-y-1.5">
              <Label>Period</Label>
              <PeriodSelector value={periodId} onChange={setPeriodId} className="w-[280px]" />
            </div>
            <div className="space-y-1.5">
              <Label>Comparative Period</Label>
              <PeriodSelector
                value={comparativePeriodId}
                onChange={setComparativePeriodId}
                placeholder="Comparative (optional)"
                className="w-[280px]"
              />
            </div>
            <div className="flex items-center gap-2">
              <Switch checked={ytd} onCheckedChange={setYtd} id="ytd" />
              <Label htmlFor="ytd">Year-to-Date</Label>
            </div>
          </div>
        </CardContent>
      </Card>

      {!periodId ? (
        <Card>
          <CardContent className="py-12 text-center text-muted-foreground">
            Select a period to view the Profit & Loss statement.
          </CardContent>
        </Card>
      ) : isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 15 }).map((_, i) => (
            <Skeleton key={i} className="h-10 w-full" />
          ))}
        </div>
      ) : (
        <Card>
          <CardHeader>
            <CardTitle className="text-base">
              Profit & Loss — {data?.period?.name ?? ''}
              {ytd && ' (YTD)'}
            </CardTitle>
          </CardHeader>
          <CardContent className="p-0">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Account</TableHead>
                  <TableHead className="text-right">Amount</TableHead>
                  {data?.comparativePeriod && (
                    <TableHead className="text-right">Comparative</TableHead>
                  )}
                </TableRow>
              </TableHeader>
              <TableBody>
                {/* Revenue sections */}
                <TableRow className="bg-green-50 dark:bg-green-950/30">
                  <TableCell colSpan={3} className="font-bold text-green-700 dark:text-green-400 py-2">
                    REVENUE
                  </TableCell>
                </TableRow>
                {data?.revenue?.map((section) => (
                  <React.Fragment key={section.name}>
                    <TableRow className="bg-muted/30">
                      <TableCell className="pl-4 font-semibold text-sm py-2" colSpan={3}>
                        {section.name}
                      </TableCell>
                    </TableRow>
                    {section.accounts.map((account) => (
                      <TableRow key={account.accountId}>
                        <TableCell className="pl-8 text-sm">{account.accountCode} — {account.accountName}</TableCell>
                        <TableCell className="text-right tabular-nums text-sm">{formatNumber(account.amount)}</TableCell>
                        {data.comparativePeriod && (
                          <TableCell className="text-right tabular-nums text-sm text-muted-foreground">
                            {account.comparativeAmount !== null ? formatNumber(account.comparativeAmount) : '—'}
                          </TableCell>
                        )}
                      </TableRow>
                    ))}
                    <TableRow className="bg-muted/20">
                      <TableCell className="pl-4 font-semibold text-sm">Total {section.name}</TableCell>
                      <TableCell className="text-right tabular-nums font-semibold text-sm">{formatNumber(section.total)}</TableCell>
                      {data.comparativePeriod && (
                        <TableCell className="text-right tabular-nums font-semibold text-sm text-muted-foreground">
                          {section.comparativeTotal !== null ? formatNumber(section.comparativeTotal) : '—'}
                        </TableCell>
                      )}
                    </TableRow>
                  </React.Fragment>
                ))}
                <TableRow className="bg-green-100 dark:bg-green-900/30 font-bold">
                  <TableCell>TOTAL REVENUE</TableCell>
                  <TableCell className="text-right tabular-nums text-green-700 dark:text-green-400">
                    {formatNumber(data?.totalRevenue ?? 0)}
                  </TableCell>
                  {data?.comparativePeriod && (
                    <TableCell className="text-right tabular-nums text-muted-foreground">
                      {formatNumber(data?.comparativeTotalRevenue ?? 0)}
                    </TableCell>
                  )}
                </TableRow>

                {/* Expense sections */}
                <TableRow className="bg-red-50 dark:bg-red-950/30">
                  <TableCell colSpan={3} className="font-bold text-red-700 dark:text-red-400 py-2">
                    EXPENSES
                  </TableCell>
                </TableRow>
                {data?.expenses?.map((section) => (
                  <React.Fragment key={section.name}>
                    <TableRow className="bg-muted/30">
                      <TableCell className="pl-4 font-semibold text-sm py-2" colSpan={3}>
                        {section.name}
                      </TableCell>
                    </TableRow>
                    {section.accounts.map((account) => (
                      <TableRow key={account.accountId}>
                        <TableCell className="pl-8 text-sm">{account.accountCode} — {account.accountName}</TableCell>
                        <TableCell className="text-right tabular-nums text-sm">{formatNumber(account.amount)}</TableCell>
                        {data.comparativePeriod && (
                          <TableCell className="text-right tabular-nums text-sm text-muted-foreground">
                            {account.comparativeAmount !== null ? formatNumber(account.comparativeAmount) : '—'}
                          </TableCell>
                        )}
                      </TableRow>
                    ))}
                    <TableRow className="bg-muted/20">
                      <TableCell className="pl-4 font-semibold text-sm">Total {section.name}</TableCell>
                      <TableCell className="text-right tabular-nums font-semibold text-sm">{formatNumber(section.total)}</TableCell>
                      {data.comparativePeriod && (
                        <TableCell className="text-right tabular-nums font-semibold text-sm text-muted-foreground">
                          {section.comparativeTotal !== null ? formatNumber(section.comparativeTotal) : '—'}
                        </TableCell>
                      )}
                    </TableRow>
                  </React.Fragment>
                ))}
                <TableRow className="bg-red-100 dark:bg-red-900/30 font-bold">
                  <TableCell>TOTAL EXPENSES</TableCell>
                  <TableCell className="text-right tabular-nums text-red-700 dark:text-red-400">
                    {formatNumber(data?.totalExpenses ?? 0)}
                  </TableCell>
                  {data?.comparativePeriod && (
                    <TableCell className="text-right tabular-nums text-muted-foreground">
                      {formatNumber(data?.comparativeTotalExpenses ?? 0)}
                    </TableCell>
                  )}
                </TableRow>

                {/* Net Profit */}
                <TableRow className={cn(
                  'font-bold text-base',
                  (data?.netProfit ?? 0) >= 0
                    ? 'bg-green-200 dark:bg-green-900/50'
                    : 'bg-red-200 dark:bg-red-900/50'
                )}>
                  <TableCell>NET PROFIT / (LOSS)</TableCell>
                  <TableCell className={cn(
                    'text-right tabular-nums text-lg',
                    (data?.netProfit ?? 0) >= 0 ? 'text-green-700' : 'text-red-700'
                  )}>
                    {formatNumber(data?.netProfit ?? 0)}
                  </TableCell>
                  {data?.comparativePeriod && (
                    <TableCell className="text-right tabular-nums text-muted-foreground">
                      {formatNumber(data?.comparativeNetProfit ?? 0)}
                    </TableCell>
                  )}
                </TableRow>
              </TableBody>
            </Table>
          </CardContent>
        </Card>
      )}
    </div>
  )
}
