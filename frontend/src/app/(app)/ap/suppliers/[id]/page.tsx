'use client'

import * as React from 'react'
import { useParams } from 'next/navigation'
import Link from 'next/link'
import { useSupplier } from '@/hooks/ap/useSuppliers'
import { useApInvoices } from '@/hooks/ap/useApInvoices'
import { useApPayments } from '@/hooks/ap/useApPayments'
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

export default function SupplierDetailPage() {
  const params = useParams()
  const id = Number(params.id)

  const { data: supplier, isLoading } = useSupplier(id)
  const { data: invoicesData } = useApInvoices({ supplierId: id, pageSize: 10 })
  const { data: paymentsData } = useApPayments({ supplierId: id, pageSize: 10 })

  const invoices = Array.isArray(invoicesData) ? invoicesData : invoicesData?.data ?? []
  const payments = Array.isArray(paymentsData) ? paymentsData : paymentsData?.data ?? []

  if (isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-20 w-full" />
        <div className="grid grid-cols-3 gap-4">
          {Array.from({ length: 3 }).map((_, i) => <Skeleton key={i} className="h-24" />)}
        </div>
      </div>
    )
  }

  if (!supplier) {
    return (
      <div className="text-center py-12">
        <p className="text-muted-foreground">Supplier not found.</p>
        <Link href="/ap/suppliers" className="text-primary hover:underline mt-2 inline-block">Back to suppliers</Link>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title={supplier.name}
        description={`${supplier.code} | ${supplier.city || supplier.country || 'No location'}`}
        breadcrumbs={[
          { label: 'Accounts Payable', href: '/ap/invoices' },
          { label: 'Suppliers', href: '/ap/suppliers' },
          { label: supplier.name },
        ]}
      />

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Current Balance</p>
            <AmountDisplay amount={supplier.currentBalance} className="text-lg font-bold" />
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Payment Terms</p>
            <p className="font-semibold">{supplier.paymentTerms} days</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Credit Limit</p>
            <AmountDisplay amount={supplier.creditLimit} className="font-semibold" />
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Status</p>
            <Badge variant={supplier.isActive ? 'success' : 'secondary'}>
              {supplier.isActive ? 'Active' : 'Inactive'}
            </Badge>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader><CardTitle className="text-base">Contact Information</CardTitle></CardHeader>
        <CardContent>
          <div className="grid grid-cols-2 gap-x-8 gap-y-3 text-sm">
            <div><span className="text-muted-foreground">Email:</span><span className="ml-2">{supplier.email || '—'}</span></div>
            <div><span className="text-muted-foreground">Phone:</span><span className="ml-2">{supplier.phone || '—'}</span></div>
            <div><span className="text-muted-foreground">Contact:</span><span className="ml-2">{supplier.contactPerson || '—'}</span></div>
            <div><span className="text-muted-foreground">Tax ID:</span><span className="ml-2">{supplier.taxId || '—'}</span></div>
            <div><span className="text-muted-foreground">Address:</span><span className="ml-2">{supplier.address || '—'}</span></div>
            <div><span className="text-muted-foreground">City:</span><span className="ml-2">{supplier.city || '—'}, {supplier.country || ''}</span></div>
          </div>
        </CardContent>
      </Card>

      <Tabs defaultValue="invoices">
        <TabsList>
          <TabsTrigger value="invoices">Invoices</TabsTrigger>
          <TabsTrigger value="payments">Payments</TabsTrigger>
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
                    <TableRow>
                      <TableCell colSpan={6} className="text-center text-muted-foreground py-8">No invoices found.</TableCell>
                    </TableRow>
                  ) : invoices.map((inv: Record<string, unknown>) => (
                    <TableRow key={inv.id as number}>
                      <TableCell>
                        <Link href={`/ap/invoices/${inv.id}`} className="font-mono text-xs text-primary hover:underline">
                          {inv.invoiceNumber as string}
                        </Link>
                      </TableCell>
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

        <TabsContent value="payments" className="mt-4">
          <Card>
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Payment #</TableHead>
                    <TableHead>Date</TableHead>
                    <TableHead className="text-right">Amount</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {payments.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={4} className="text-center text-muted-foreground py-8">No payments found.</TableCell>
                    </TableRow>
                  ) : payments.map((pmt: Record<string, unknown>) => (
                    <TableRow key={pmt.id as number}>
                      <TableCell className="font-mono text-xs">{pmt.paymentNumber as string}</TableCell>
                      <TableCell className="text-xs text-muted-foreground">{formatDate(pmt.date as string)}</TableCell>
                      <TableCell className="text-right"><AmountDisplay amount={pmt.totalAmount as number} showCurrency={false} className="text-sm" /></TableCell>
                      <TableCell><StatusBadge status={pmt.status as string} /></TableCell>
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
