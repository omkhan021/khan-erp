'use client'

import * as React from 'react'
import { useParams } from 'next/navigation'
import Link from 'next/link'
import { useCustomer } from '@/hooks/ar/useCustomers'
import { useArInvoices } from '@/hooks/ar/useArInvoices'
import { useArReceipts } from '@/hooks/ar/useArReceipts'
import { PageHeader } from '@/components/shared/PageHeader'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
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
import { formatDate } from '@/lib/utils'

export default function CustomerDetailPage() {
  const params = useParams()
  const id = Number(params.id)

  const { data: customer, isLoading } = useCustomer(id)
  const { data: invoicesData } = useArInvoices({ customerId: id, pageSize: 10 })
  const { data: receiptsData } = useArReceipts({ customerId: id, pageSize: 10 })

  const invoices = Array.isArray(invoicesData) ? invoicesData : invoicesData?.data ?? []
  const receipts = Array.isArray(receiptsData) ? receiptsData : receiptsData?.data ?? []

  if (isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-20 w-full" />
        <div className="grid grid-cols-3 gap-4">{Array.from({ length: 3 }).map((_, i) => <Skeleton key={i} className="h-24" />)}</div>
      </div>
    )
  }

  if (!customer) {
    return (
      <div className="text-center py-12">
        <p className="text-muted-foreground">Customer not found.</p>
        <Link href="/ar/customers" className="text-primary hover:underline mt-2 inline-block">Back to customers</Link>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title={customer.name}
        description={`${customer.code} | ${customer.city || customer.country || 'No location'}`}
        breadcrumbs={[
          { label: 'Accounts Receivable', href: '/ar/invoices' },
          { label: 'Customers', href: '/ar/customers' },
          { label: customer.name },
        ]}
      />

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Current Balance</p><AmountDisplay amount={customer.currentBalance} className="text-lg font-bold" /></CardContent></Card>
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Credit Limit</p><AmountDisplay amount={customer.creditLimit} className="font-semibold" /></CardContent></Card>
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Payment Terms</p><p className="font-semibold">{customer.paymentTerms} days</p></CardContent></Card>
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Status</p><Badge variant={customer.isActive ? 'success' : 'secondary'}>{customer.isActive ? 'Active' : 'Inactive'}</Badge></CardContent></Card>
      </div>

      <Card>
        <CardHeader><CardTitle className="text-base">Contact Information</CardTitle></CardHeader>
        <CardContent>
          <div className="grid grid-cols-2 gap-x-8 gap-y-3 text-sm">
            <div><span className="text-muted-foreground">Email:</span><span className="ml-2">{customer.email || '—'}</span></div>
            <div><span className="text-muted-foreground">Phone:</span><span className="ml-2">{customer.phone || '—'}</span></div>
            <div><span className="text-muted-foreground">Contact:</span><span className="ml-2">{customer.contactPerson || '—'}</span></div>
            <div><span className="text-muted-foreground">Tax ID:</span><span className="ml-2">{customer.taxId || '—'}</span></div>
            <div><span className="text-muted-foreground">Address:</span><span className="ml-2">{customer.address || '—'}</span></div>
            <div><span className="text-muted-foreground">City:</span><span className="ml-2">{customer.city || '—'}, {customer.country || ''}</span></div>
          </div>
        </CardContent>
      </Card>

      <Tabs defaultValue="invoices">
        <TabsList>
          <TabsTrigger value="invoices">Invoices</TabsTrigger>
          <TabsTrigger value="receipts">Receipts</TabsTrigger>
        </TabsList>

        <TabsContent value="invoices" className="mt-4">
          <Card>
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Invoice #</TableHead>
                    <TableHead>Date</TableHead>
                    <TableHead>Due Date</TableHead>
                    <TableHead className="text-right">Total</TableHead>
                    <TableHead className="text-right">Due</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {invoices.length === 0 ? (
                    <TableRow><TableCell colSpan={6} className="text-center text-muted-foreground py-8">No invoices found.</TableCell></TableRow>
                  ) : invoices.map((inv: Record<string, unknown>) => (
                    <TableRow key={inv.id as number}>
                      <TableCell><Link href={`/ar/invoices/${inv.id}`} className="font-mono text-xs text-primary hover:underline">{inv.invoiceNumber as string}</Link></TableCell>
                      <TableCell className="text-xs text-muted-foreground">{formatDate(inv.date as string)}</TableCell>
                      <TableCell className="text-xs text-muted-foreground">{formatDate(inv.dueDate as string)}</TableCell>
                      <TableCell className="text-right"><AmountDisplay amount={inv.total as number} showCurrency={false} className="text-sm" /></TableCell>
                      <TableCell className="text-right"><AmountDisplay amount={inv.amountDue as number} showCurrency={false} className="text-sm" /></TableCell>
                      <TableCell><StatusBadge status={inv.status as string} /></TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="receipts" className="mt-4">
          <Card>
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Receipt #</TableHead>
                    <TableHead>Date</TableHead>
                    <TableHead className="text-right">Amount</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {receipts.length === 0 ? (
                    <TableRow><TableCell colSpan={4} className="text-center text-muted-foreground py-8">No receipts found.</TableCell></TableRow>
                  ) : receipts.map((r: Record<string, unknown>) => (
                    <TableRow key={r.id as number}>
                      <TableCell className="font-mono text-xs">{r.receiptNumber as string}</TableCell>
                      <TableCell className="text-xs text-muted-foreground">{formatDate(r.date as string)}</TableCell>
                      <TableCell className="text-right"><AmountDisplay amount={r.totalAmount as number} showCurrency={false} className="text-sm" /></TableCell>
                      <TableCell><StatusBadge status={r.status as string} /></TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>
    </div>
  )
}
