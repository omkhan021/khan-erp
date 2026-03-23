'use client'

import * as React from 'react'
import { useRouter } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { format } from 'date-fns'
import { useCreateApPayment } from '@/hooks/ap/useApPayments'
import { useSuppliers } from '@/hooks/ap/useSuppliers'
import { useApInvoices } from '@/hooks/ap/useApInvoices'
import { PageHeader } from '@/components/shared/PageHeader'
import { PeriodSelector } from '@/components/shared/PeriodSelector'
import { DatePicker } from '@/components/shared/DatePicker'
import { AccountPicker } from '@/components/shared/AccountPicker'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { Checkbox } from '@/components/ui/checkbox'
import { formatDate, formatNumber } from '@/lib/utils'

const paymentSchema = z.object({
  supplierId: z.number({ required_error: 'Supplier is required' }),
  date: z.string().min(1),
  currencyId: z.number().default(1),
  exchangeRate: z.coerce.number().min(0).default(1),
  periodId: z.number().nullable(),
  reference: z.string().optional(),
  description: z.string().optional(),
  bankAccountId: z.number({ required_error: 'Bank account is required' }).nullable(),
})

type PaymentFormValues = z.infer<typeof paymentSchema>

interface AllocationLine {
  invoiceId: number
  invoiceNumber: string
  total: number
  amountDue: number
  amountApplied: number
  selected: boolean
}

export default function NewApPaymentPage() {
  const router = useRouter()
  const createMutation = useCreateApPayment()
  const { data: suppliersData } = useSuppliers({ pageSize: 100 })
  const suppliers = Array.isArray(suppliersData) ? suppliersData : suppliersData?.data ?? []

  const form = useForm<PaymentFormValues>({
    resolver: zodResolver(paymentSchema),
    defaultValues: {
      date: format(new Date(), 'yyyy-MM-dd'),
      currencyId: 1,
      exchangeRate: 1,
      periodId: null,
      bankAccountId: null,
    },
  })

  const selectedSupplierId = form.watch('supplierId')

  const { data: invoicesData } = useApInvoices({
    supplierId: selectedSupplierId,
    status: 'POSTED',
    pageSize: 50,
  })

  const openInvoices = React.useMemo(() => {
    const inv = Array.isArray(invoicesData) ? invoicesData : invoicesData?.data ?? []
    return inv.filter((i: Record<string, unknown>) => (i.amountDue as number) > 0)
  }, [invoicesData])

  const [allocations, setAllocations] = React.useState<AllocationLine[]>([])

  React.useEffect(() => {
    setAllocations(
      openInvoices.map((inv: Record<string, unknown>) => ({
        invoiceId: inv.id as number,
        invoiceNumber: inv.invoiceNumber as string,
        total: inv.total as number,
        amountDue: inv.amountDue as number,
        amountApplied: 0,
        selected: false,
      }))
    )
  }, [openInvoices])

  const totalApplied = allocations.reduce((sum, a) => sum + (a.selected ? a.amountApplied : 0), 0)

  const onSubmit = async (values: PaymentFormValues) => {
    const lines = allocations
      .filter((a) => a.selected && a.amountApplied > 0)
      .map((a) => ({ invoiceId: a.invoiceId, amountApplied: a.amountApplied, discount: 0 }))

    await createMutation.mutateAsync({
      supplierId: values.supplierId,
      date: values.date,
      currencyId: values.currencyId,
      exchangeRate: values.exchangeRate,
      periodId: values.periodId!,
      reference: values.reference,
      description: values.description,
      bankAccountId: values.bankAccountId!,
      lines,
    })
    router.push('/ap/payments')
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="New AP Payment"
        description="Record a supplier payment"
        breadcrumbs={[
          { label: 'Accounts Payable', href: '/ap/payments' },
          { label: 'Payments', href: '/ap/payments' },
          { label: 'New' },
        ]}
      />

      <Form {...form}>
        <form className="space-y-6">
          <Card>
            <CardHeader><CardTitle className="text-base">Payment Details</CardTitle></CardHeader>
            <CardContent>
              <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
                <FormField control={form.control} name="supplierId" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Supplier</FormLabel>
                    <Select value={field.value ? String(field.value) : ''} onValueChange={(v) => field.onChange(Number(v))}>
                      <FormControl><SelectTrigger><SelectValue placeholder="Select supplier" /></SelectTrigger></FormControl>
                      <SelectContent>
                        {suppliers.map((s: Record<string, unknown>) => (
                          <SelectItem key={s.id as number} value={String(s.id)}>{s.name as string}</SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="date" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Payment Date</FormLabel>
                    <FormControl><DatePicker value={field.value} onChange={field.onChange} /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="periodId" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Period</FormLabel>
                    <FormControl><PeriodSelector value={field.value ?? undefined} onChange={field.onChange} /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="bankAccountId" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Bank Account</FormLabel>
                    <FormControl>
                      <AccountPicker value={field.value} onChange={field.onChange} accountType="ASSET" placeholder="Select bank account" />
                    </FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="reference" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Reference / Cheque #</FormLabel>
                    <FormControl><Input placeholder="Reference number" {...field} /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
              </div>
            </CardContent>
          </Card>

          {selectedSupplierId && (
            <Card>
              <CardHeader>
                <CardTitle className="text-base">Invoice Allocation</CardTitle>
                <p className="text-sm text-muted-foreground">Total Applied: <span className="font-semibold text-foreground">{formatNumber(totalApplied)}</span></p>
              </CardHeader>
              <CardContent className="p-0">
                {allocations.length === 0 ? (
                  <p className="text-sm text-muted-foreground text-center py-8">No open invoices for this supplier.</p>
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead style={{ width: 50 }}></TableHead>
                        <TableHead>Invoice #</TableHead>
                        <TableHead className="text-right">Total</TableHead>
                        <TableHead className="text-right">Amount Due</TableHead>
                        <TableHead className="text-right">Apply Amount</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {allocations.map((alloc, i) => (
                        <TableRow key={alloc.invoiceId}>
                          <TableCell>
                            <Checkbox
                              checked={alloc.selected}
                              onCheckedChange={(checked) => {
                                setAllocations((prev) => prev.map((a, idx) =>
                                  idx === i ? { ...a, selected: !!checked, amountApplied: checked ? a.amountDue : 0 } : a
                                ))
                              }}
                            />
                          </TableCell>
                          <TableCell className="font-mono text-sm">{alloc.invoiceNumber}</TableCell>
                          <TableCell className="text-right"><AmountDisplay amount={alloc.total} showCurrency={false} /></TableCell>
                          <TableCell className="text-right"><AmountDisplay amount={alloc.amountDue} showCurrency={false} /></TableCell>
                          <TableCell className="py-2">
                            <Input
                              type="number"
                              min="0"
                              max={alloc.amountDue}
                              step="0.01"
                              className="text-right w-32 ml-auto"
                              value={alloc.amountApplied}
                              disabled={!alloc.selected}
                              onChange={(e) => {
                                setAllocations((prev) => prev.map((a, idx) =>
                                  idx === i ? { ...a, amountApplied: Number(e.target.value) } : a
                                ))
                              }}
                            />
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
              </CardContent>
            </Card>
          )}

          <div className="flex items-center justify-end gap-3">
            <Button type="button" variant="outline" onClick={() => router.back()}>Cancel</Button>
            <Button type="button" loading={createMutation.isPending}
              onClick={form.handleSubmit(onSubmit)}
              disabled={totalApplied <= 0}>
              Record Payment
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
