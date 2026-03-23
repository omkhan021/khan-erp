'use client'

import * as React from 'react'
import { Download } from 'lucide-react'
import { format } from 'date-fns'
import { useBalanceSheet } from '@/hooks/gl/useGlReports'
import { PageHeader } from '@/components/shared/PageHeader'
import { DatePicker } from '@/components/shared/DatePicker'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableRow,
} from '@/components/ui/table'
import { cn, formatNumber, formatDate } from '@/lib/utils'

export default function BalanceSheetPage() {
  const [asOfDate, setAsOfDate] = React.useState<string | undefined>(
    format(new Date(), 'yyyy-MM-dd')
  )

  const { data, isLoading } = useBalanceSheet({ asOfDate })

  function SectionRows({ section }: { section: { name: string; accounts: { accountId: number; accountCode: string; accountName: string; amount: number }[]; total: number } }) {
    return (
      <>
        <TableRow className="bg-muted/30">
          <TableCell className="pl-4 font-semibold text-sm py-2" colSpan={2}>{section.name}</TableCell>
        </TableRow>
        {section.accounts.map((account) => (
          <TableRow key={account.accountId}>
            <TableCell className="pl-8 text-sm">{account.accountCode} — {account.accountName}</TableCell>
            <TableCell className="text-right tabular-nums text-sm">{formatNumber(account.amount)}</TableCell>
          </TableRow>
        ))}
        <TableRow className="bg-muted/20">
          <TableCell className="pl-4 font-semibold text-sm">Total {section.name}</TableCell>
          <TableCell className="text-right tabular-nums font-semibold text-sm">{formatNumber(section.total)}</TableCell>
        </TableRow>
      </>
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Balance Sheet"
        description="Statement of financial position as of a selected date"
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/accounts' },
          { label: 'Reports' },
          { label: 'Balance Sheet' },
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
          <div className="flex gap-4 items-end">
            <div className="space-y-1.5">
              <Label>As of Date</Label>
              <DatePicker value={asOfDate} onChange={setAsOfDate} className="w-[200px]" />
            </div>
          </div>
        </CardContent>
      </Card>

      {isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 20 }).map((_, i) => (
            <Skeleton key={i} className="h-10 w-full" />
          ))}
        </div>
      ) : (
        <div className="grid gap-4 lg:grid-cols-2">
          {/* Assets */}
          <Card>
            <CardHeader>
              <CardTitle className="text-base text-blue-700 dark:text-blue-400">ASSETS</CardTitle>
            </CardHeader>
            <CardContent className="p-0">
              <Table>
                <TableBody>
                  {data?.assets?.map((section) => (
                    <SectionRows key={section.name} section={section} />
                  ))}
                  <TableRow className="bg-blue-100 dark:bg-blue-900/30 font-bold">
                    <TableCell>TOTAL ASSETS</TableCell>
                    <TableCell className="text-right tabular-nums text-blue-700 dark:text-blue-400 text-base">
                      {formatNumber(data?.totalAssets ?? 0)}
                    </TableCell>
                  </TableRow>
                </TableBody>
              </Table>
            </CardContent>
          </Card>

          {/* Liabilities + Equity */}
          <div className="space-y-4">
            <Card>
              <CardHeader>
                <CardTitle className="text-base text-red-700 dark:text-red-400">LIABILITIES</CardTitle>
              </CardHeader>
              <CardContent className="p-0">
                <Table>
                  <TableBody>
                    {data?.liabilities?.map((section) => (
                      <SectionRows key={section.name} section={section} />
                    ))}
                    <TableRow className="bg-red-100 dark:bg-red-900/30 font-bold">
                      <TableCell>TOTAL LIABILITIES</TableCell>
                      <TableCell className="text-right tabular-nums text-red-700 dark:text-red-400 text-base">
                        {formatNumber(data?.totalLiabilities ?? 0)}
                      </TableCell>
                    </TableRow>
                  </TableBody>
                </Table>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle className="text-base text-purple-700 dark:text-purple-400">EQUITY</CardTitle>
              </CardHeader>
              <CardContent className="p-0">
                <Table>
                  <TableBody>
                    {data?.equity?.map((section) => (
                      <SectionRows key={section.name} section={section} />
                    ))}
                    <TableRow className="bg-purple-100 dark:bg-purple-900/30 font-bold">
                      <TableCell>TOTAL EQUITY</TableCell>
                      <TableCell className="text-right tabular-nums text-purple-700 dark:text-purple-400 text-base">
                        {formatNumber(data?.totalEquity ?? 0)}
                      </TableCell>
                    </TableRow>
                    <TableRow className={cn(
                      'font-bold text-base',
                      data?.totalAssets === (data?.totalLiabilities ?? 0) + (data?.totalEquity ?? 0)
                        ? 'bg-green-100 dark:bg-green-900/30'
                        : 'bg-red-100 dark:bg-red-900/30'
                    )}>
                      <TableCell>TOTAL LIABILITIES + EQUITY</TableCell>
                      <TableCell className="text-right tabular-nums text-base">
                        {formatNumber((data?.totalLiabilities ?? 0) + (data?.totalEquity ?? 0))}
                      </TableCell>
                    </TableRow>
                  </TableBody>
                </Table>
              </CardContent>
            </Card>
          </div>
        </div>
      )}
    </div>
  )
}
