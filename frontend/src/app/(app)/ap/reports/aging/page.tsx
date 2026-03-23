'use client'

import * as React from 'react'
import { useQuery } from '@tanstack/react-query'
import { Download } from 'lucide-react'
import { format } from 'date-fns'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import { PageHeader } from '@/components/shared/PageHeader'
import { DatePicker } from '@/components/shared/DatePicker'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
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
import { cn, formatNumber } from '@/lib/utils'
import type { AgingReport } from '@/types/ap.types'

export default function ApAgingPage() {
  const [asOfDate, setAsOfDate] = React.useState<string | undefined>(
    format(new Date(), 'yyyy-MM-dd')
  )

  const { data, isLoading } = useQuery({
    queryKey: ['ap', 'aging', asOfDate],
    queryFn: () => api.get<AgingReport>(API_ROUTES.AP_AGING, { params: { asOfDate } }) as unknown as AgingReport,
    enabled: !!asOfDate,
  })

  const buckets = data?.buckets ?? []
  const totals = data?.totals

  function AmountCell({ amount, className }: { amount: number; className?: string }) {
    return (
      <TableCell className={cn('text-right tabular-nums text-sm', amount > 0 && 'text-red-600 font-medium', className)}>
        {amount > 0 ? formatNumber(amount) : '—'}
      </TableCell>
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="AP Aging Report"
        description="Supplier balances by aging buckets"
        breadcrumbs={[
          { label: 'Accounts Payable', href: '/ap/invoices' },
          { label: 'Reports' },
          { label: 'Aging' },
        ]}
        actions={
          <Button variant="outline" size="sm">
            <Download className="h-4 w-4" />Export
          </Button>
        }
      />

      <Card>
        <CardContent className="pt-6">
          <div className="flex gap-4 items-end">
            <div className="space-y-1.5">
              <Label>As of Date</Label>
              <DatePicker value={asOfDate} onChange={setAsOfDate} className="w-[200px]" />
            </div>
          </div>
        </CardContent>
      </Card>

      {isLoading ? (
        <div className="space-y-2">{Array.from({ length: 10 }).map((_, i) => <Skeleton key={i} className="h-10 w-full" />)}</div>
      ) : (
        <Card>
          <CardContent className="p-0">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Supplier</TableHead>
                  <TableHead className="text-right">Current</TableHead>
                  <TableHead className="text-right">1-30 Days</TableHead>
                  <TableHead className="text-right">31-60 Days</TableHead>
                  <TableHead className="text-right">61-90 Days</TableHead>
                  <TableHead className="text-right">91-120 Days</TableHead>
                  <TableHead className="text-right">120+ Days</TableHead>
                  <TableHead className="text-right font-semibold">Total</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {buckets.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8} className="text-center text-muted-foreground py-8">No outstanding payables.</TableCell>
                  </TableRow>
                ) : buckets.map((bucket) => (
                  <TableRow key={bucket.supplierId}>
                    <TableCell className="text-sm font-medium">{bucket.supplierName}</TableCell>
                    <AmountCell amount={bucket.current} />
                    <AmountCell amount={bucket.days1to30} />
                    <AmountCell amount={bucket.days31to60} />
                    <AmountCell amount={bucket.days61to90} />
                    <AmountCell amount={bucket.days91to120} />
                    <AmountCell amount={bucket.over120} />
                    <TableCell className="text-right tabular-nums text-sm font-bold">{formatNumber(bucket.total)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
              {totals && (
                <TableFooter>
                  <TableRow className="font-bold">
                    <TableCell>TOTALS</TableCell>
                    <TableCell className="text-right tabular-nums">{formatNumber(totals.current)}</TableCell>
                    <TableCell className="text-right tabular-nums">{formatNumber(totals.days1to30)}</TableCell>
                    <TableCell className="text-right tabular-nums">{formatNumber(totals.days31to60)}</TableCell>
                    <TableCell className="text-right tabular-nums">{formatNumber(totals.days61to90)}</TableCell>
                    <TableCell className="text-right tabular-nums">{formatNumber(totals.days91to120)}</TableCell>
                    <TableCell className="text-right tabular-nums">{formatNumber(totals.over120)}</TableCell>
                    <TableCell className="text-right tabular-nums text-base">{formatNumber(totals.total)}</TableCell>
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
