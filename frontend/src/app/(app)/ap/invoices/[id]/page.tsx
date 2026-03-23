'use client'

import * as React from 'react'
import { useParams } from 'next/navigation'
import Link from 'next/link'
import { useApInvoice, useApproveApInvoice, usePostApInvoice } from '@/hooks/ap/useApInvoices'
import { PageHeader } from '@/components/shared/PageHeader'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { ConfirmDialog } from '@/components/shared/ConfirmDialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  TableFooter,
} from '@/components/ui/table'
import { formatDate, formatNumber } from '@/lib/utils'
import { CheckCircle2, Send } from 'lucide-react'

export default function ApInvoiceDetailPage() {
  const params = useParams()
  const id = Number(params.id)
  const [action, setAction] = React.useState<'approve' | 'post' | null>(null)

  const { data: invoice, isLoading } = useApInvoice(id)
  const approveMutation = useApproveApInvoice()
  const postMutation = usePostApInvoice()

  if (isLoading) {
    return <div className="space-y-4">{Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-24 w-full" />)}</div>
  }

  if (!invoice) {
    return <div className="text-center py-12"><p className="text-muted-foreground">Invoice not found.</p><Link href="/ap/invoices" className="text-primary hover:underline mt-2 inline-block">Back to invoices</Link></div>
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title={invoice.invoiceNumber}
        description={`Supplier: ${invoice.supplier?.name}`}
        breadcrumbs={[
          { label: 'Accounts Payable', href: '/ap/invoices' },
          { label: 'Invoices', href: '/ap/invoices' },
          { label: invoice.invoiceNumber },
        ]}
        actions={
          <div className="flex gap-2">
            <StatusBadge status={invoice.status} />
            {invoice.status === 'SUBMITTED' && (
              <Button size="sm" variant="outline" onClick={() => setAction('approve')}>
                <CheckCircle2 className="h-4 w-4" />Approve
              </Button>
            )}
            {invoice.status === 'APPROVED' && (
              <Button size="sm" onClick={() => setAction('post')}>
                <Send className="h-4 w-4" />Post
              </Button>
            )}
          </div>
        }
      />

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Invoice Date</p><p className="font-medium">{formatDate(invoice.date)}</p></CardContent></Card>
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Due Date</p><p className="font-medium">{formatDate(invoice.dueDate)}</p></CardContent></Card>
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Total</p><AmountDisplay amount={invoice.total} className="font-bold text-lg" /></CardContent></Card>
        <Card><CardContent className="p-4"><p className="text-xs text-muted-foreground mb-1">Amount Due</p><AmountDisplay amount={invoice.amountDue} className="font-bold text-lg" colorize /></CardContent></Card>
      </div>

      <Card>
        <CardHeader><CardTitle className="text-base">Invoice Lines</CardTitle></CardHeader>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>#</TableHead>
                <TableHead>Description</TableHead>
                <TableHead className="text-right">Qty</TableHead>
                <TableHead className="text-right">Unit Price</TableHead>
                <TableHead className="text-right">Disc %</TableHead>
                <TableHead className="text-right">Tax %</TableHead>
                <TableHead className="text-right">Line Total</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {invoice.lines.map((line, i) => (
                <TableRow key={line.id ?? i}>
                  <TableCell className="text-muted-foreground text-xs">{i + 1}</TableCell>
                  <TableCell className="text-sm">{line.description}</TableCell>
                  <TableCell className="text-right text-sm">{formatNumber(line.quantity, 3)}</TableCell>
                  <TableCell className="text-right text-sm">{formatNumber(line.unitPrice)}</TableCell>
                  <TableCell className="text-right text-sm">{line.discount > 0 ? `${line.discount}%` : '—'}</TableCell>
                  <TableCell className="text-right text-sm">{line.taxRate > 0 ? `${line.taxRate}%` : '—'}</TableCell>
                  <TableCell className="text-right"><AmountDisplay amount={line.lineTotal} showCurrency={false} /></TableCell>
                </TableRow>
              ))}
            </TableBody>
            <TableFooter>
              <TableRow><TableCell colSpan={6} className="text-right">Subtotal</TableCell><TableCell className="text-right"><AmountDisplay amount={invoice.subtotal} showCurrency={false} /></TableCell></TableRow>
              <TableRow><TableCell colSpan={6} className="text-right">Tax</TableCell><TableCell className="text-right"><AmountDisplay amount={invoice.taxAmount} showCurrency={false} /></TableCell></TableRow>
              <TableRow className="font-bold"><TableCell colSpan={6} className="text-right">TOTAL</TableCell><TableCell className="text-right"><AmountDisplay amount={invoice.total} showCurrency={false} /></TableCell></TableRow>
            </TableFooter>
          </Table>
        </CardContent>
      </Card>

      <ConfirmDialog
        open={action !== null}
        onOpenChange={(open) => !open && setAction(null)}
        title={action === 'approve' ? 'Approve Invoice' : 'Post Invoice'}
        description={action === 'approve' ? 'Approve this invoice for payment processing?' : 'Post this invoice to GL accounts?'}
        confirmLabel={action === 'approve' ? 'Approve' : 'Post'}
        onConfirm={async () => {
          if (action === 'approve') await approveMutation.mutateAsync(id)
          if (action === 'post') await postMutation.mutateAsync(id)
          setAction(null)
        }}
        isLoading={approveMutation.isPending || postMutation.isPending}
      />
    </div>
  )
}
