'use client'

import * as React from 'react'
import { useQuery } from '@tanstack/react-query'
import { Download, Printer } from 'lucide-react'
import { format } from 'date-fns'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import { useCustomers } from '@/hooks/ar/useCustomers'
import { PageHeader } from '@/components/shared/PageHeader'
import { DatePicker } from '@/components/shared/DatePicker'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { formatDate, formatNumber } from '@/lib/utils'
import type { CustomerStatement } from '@/types/ar.types'

export default function CustomerStatementPage() {
  const [customerId, setCustomerId] = React.useState<number | undefined>()
  const [fromDate, setFromDate] = React.useState<string | undefined>(
    format(new Date(new Date().getFullYear(), 0, 1), 'yyyy-MM-dd')
  )
  const [toDate, setToDate] = React.useState<string | undefined>(
    format(new Date(), 'yyyy-MM-dd')
  )

  const { data: customersData } = useCustomers({ pageSize: 200, isActive: true })
  const customers = Array.isArray(customersData) ? customersData : customersData?.data ?? []

  const { data: statement, isLoading } = useQuery({
    queryKey: ['ar', 'statement', customerId, fromDate, toDate],
    queryFn: () =>
      api.get<CustomerStatement>(API_ROUTES.AR_STATEMENT, {
        params: { customerId, fromDate, toDate },
      }) as unknown as CustomerStatement,
    enabled: !!customerId && !!fromDate && !!toDate,
  })

  return (
    <div className="space-y-6">
      <PageHeader
        title="Customer Statement"
        description="Account statement for a specific customer and date range"
        breadcrumbs={[
          { label: 'Accounts Receivable', href: '/ar/invoices' },
          { label: 'Reports' },
          { label: 'Statement' },
        ]}
        actions={
          <div className="flex gap-2">
            <Button variant="outline" size="sm"><Printer className="h-4 w-4" />Print</Button>
            <Button variant="outline" size="sm"><Download className="h-4 w-4" />Export</Button>
          </div>
        }
      />

      <Card>
        <CardContent className="pt-6">
          <div className="flex flex-wrap gap-4 items-end">
            <div className="space-y-1.5">
              <Label>Customer</Label>
              <Select value={customerId ? String(customerId) : ''} onValueChange={(v) => setCustomerId(Number(v))}>
                <SelectTrigger className="w-[260px]"><SelectValue placeholder="Select customer" /></SelectTrigger>
                <SelectContent>
                  {customers.map((c: Record<string, unknown>) => (
                    <SelectItem key={c.id as number} value={String(c.id)}>{c.name as string}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5">
              <Label>From Date</Label>
              <DatePicker value={fromDate} onChange={setFromDate} className="w-[180px]" />
            </div>
            <div className="space-y-1.5">
              <Label>To Date</Label>
              <DatePicker value={toDate} onChange={setToDate} className="w-[180px]" />
            </div>
          </div>
        </CardContent>
      </Card>

      {!customerId ? (
        <Card>
          <CardContent className="py-12 text-center text-muted-foreground">
            Select a customer to generate their account statement.
          </CardContent>
        </Card>
      ) : isLoading ? (
        <div className="space-y-2">{Array.from({ length: 10 }).map((_, i) => <Skeleton key={i} className="h-10 w-full" />)}</div>
      ) : statement ? (
        <Card>
          <CardHeader>
            <CardTitle className="text-base">{statement.customer?.name} — Account Statement</CardTitle>
            <CardDescription>
              {formatDate(statement.fromDate)} to {formatDate(statement.toDate)}
            </CardDescription>
          </CardHeader>
          <CardContent className="p-0">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Date</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Reference</TableHead>
                  <TableHead>Description</TableHead>
                  <TableHead className="text-right">Debit</TableHead>
                  <TableHead className="text-right">Credit</TableHead>
                  <TableHead className="text-right">Balance</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                <TableRow className="bg-muted/30 font-medium">
                  <TableCell colSpan={6} className="text-right text-sm">Opening Balance</TableCell>
                  <TableCell className="text-right">
                    <AmountDisplay amount={statement.openingBalance} showCurrency={false} />
                  </TableCell>
                </TableRow>
                {statement.transactions?.map((tx, i) => (
                  <TableRow key={i}>
                    <TableCell className="text-xs text-muted-foreground">{formatDate(tx.date)}</TableCell>
                    <TableCell className="text-xs font-medium">{tx.type}</TableCell>
                    <TableCell className="text-xs font-mono">{tx.reference}</TableCell>
                    <TableCell className="text-sm">{tx.description}</TableCell>
                    <TableCell className="text-right">
                      {tx.debit > 0 ? <AmountDisplay amount={tx.debit} showCurrency={false} className="text-sm" /> : '—'}
                    </TableCell>
                    <TableCell className="text-right">
                      {tx.credit > 0 ? <AmountDisplay amount={tx.credit} showCurrency={false} className="text-sm" /> : '—'}
                    </TableCell>
                    <TableCell className="text-right">
                      <AmountDisplay amount={tx.balance} showCurrency={false} className="text-sm font-medium" />
                    </TableCell>
                  </TableRow>
                ))}
                <TableRow className="bg-muted/50 font-bold">
                  <TableCell colSpan={6} className="text-right">Closing Balance</TableCell>
                  <TableCell className="text-right">
                    <AmountDisplay amount={statement.closingBalance} showCurrency={false} className="text-base" />
                  </TableCell>
                </TableRow>
              </TableBody>
            </Table>
          </CardContent>
        </Card>
      ) : null}
    </div>
  )
}
