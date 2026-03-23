'use client'

import * as React from 'react'
import { useRouter } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { format } from 'date-fns'
import { useCreateArReceipt } from '@/hooks/ar/useArReceipts'
import { useCustomers } from '@/hooks/ar/useCustomers'
import { useArInvoices } from '@/hooks/ar/useArInvoices'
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

const receiptSchema = z.object({
  customerId: z.number({ required_error: 'Customer is required' }),
  date: z.string().min(1),
  currencyId: z.number().default(1),
  exchangeRate: z.coerce.number().min(0).default(1),
  periodId: z.number().nullable(),
  reference: z.string().optional(),
  description: z.string().optional(),
  bankAccountId: z.number().nullable(),
})

type ReceiptFormValues = z.infer<typeof receiptSchema>

interface AllocationLine {
  invoiceId: number
  invoiceNumber: string
  total: number
  amountDue: number
  amountApplied: number
  selected: boolean
}

export default function NewArReceiptPage() {
  const router = useRouter()
  const createMutation = useCreateArReceipt()
  const { data: customersData } = useCustomers({ pageSize: 100 })
  const customers = Array.isArray(customersData) ? customersData : customersData?.data ?? []

  const form = useForm<ReceiptFormValues>({
    resolver: zodResolver(receiptSchema),
    defaultValues: {
      date: format(new Date(), 'yyyy-MM-dd'),
      currencyId: 1,
      exchangeRate: 1,
      periodId: null,
      bankAccountId: null,
    },
  })

  const selectedCustomerId = form.watch('customerId')

  const { data: invoicesData } = useArInvoices({
    customerId: selectedCustomerId,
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

  const onSubmit = async (values: ReceiptFormValues) => {
    const lines = allocations
      .filter((a) => a.selected && a.amountApplied > 0)
      .map((a) => ({ invoiceId: a.invoiceId, amountApplied: a.amountApplied, discount: 0 }))

    await createMutation.mutateAsync({
      customerId: values.customerId,
      date: values.date,
      currencyId: values.currencyId,
      exchangeRate: values.exchangeRate,
      periodId: values.periodId!,
      reference: values.reference,
      description: values.description,
      bankAccountId: values.bankAccountId!,
      lines,
    })
    router.push('/ar/receipts')
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="New AR Receipt"
        description="Record a customer receipt"
        breadcrumbs={[
          { label: 'Accounts Receivable', href: '/ar/receipts' },
          { label: 'Receipts', href: '/ar/receipts' },
          { label: 'New' },
        ]}
      />

      <Form {...form}>
        <form className="space-y-6">
          <Card>
            <CardHeader><CardTitle className="text-base">Receipt Details</CardTitle></CardHeader>
            <CardContent>
              <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
                <FormField control={form.control} name="customerId" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Customer</FormLabel>
                    <Select value={field.value ? String(field.value) : ''} onValueChange={(v) => field.onChange(Number(v))}>
                      <FormControl><SelectTrigger><SelectValue placeholder="Select customer" /></SelectTrigger></FormControl>
                      <SelectContent>
                        {customers.map((c: Record<string, unknown>) => (
                          <SelectItem key={c.id as number} value={String(c.id)}>{c.name as string}</SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="date" render={({ field }) => (
                  <FormItem><FormLabel>Receipt Date</FormLabel><FormControl><DatePicker value={field.value} onChange={field.onChange} /></FormControl><FormMessage /></FormItem>
                )} />
                <FormField control={form.control} name="periodId" render={({ field }) => (
                  <FormItem><FormLabel>Period</FormLabel><FormControl><PeriodSelector value={field.value ?? undefined} onChange={field.onChange} /></FormControl><FormMessage /></FormItem>
                )} />
                <FormField control={form.control} name="bankAccountId" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Bank Account</FormLabel>
                    <FormControl><AccountPicker value={field.value} onChange={field.onChange} accountType="ASSET" placeholder="Select bank account" /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="reference" render={({ field }) => (
                  <FormItem><FormLabel>Reference</FormLabel><FormControl><Input placeholder="Cheque / transfer reference" {...field} /></FormControl><FormMessage /></FormItem>
                )} />
              </div>
            </CardContent>
          </Card>

          {selectedCustomerId && (
            <Card>
              <CardHeader>
                <CardTitle className="text-base">Invoice Allocation</CardTitle>
                <p className="text-sm text-muted-foreground">Total Applied: <span className="font-semibold text-foreground">{formatNumber(totalApplied)}</span></p>
              </CardHeader>
              <CardContent className="p-0">
                {allocations.length === 0 ? (
                  <p className="text-sm text-muted-foreground text-center py-8">No open invoices for this customer.</p>
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead style={{ width: 50 }}></TableHead>
                        <TableHead>Invoice #</TableHead>
                        <TableHead>Due Date</TableHead>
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
                          <TableCell className="text-sm text-muted-foreground">
                            {openInvoices[i] ? formatDate((openInvoices[i] as Record<string, unknown>).dueDate as string) : '—'}
                          </TableCell>
                          <TableCell className="text-right"><AmountDisplay amount={alloc.total} showCurrency={false} /></TableCell>
                          <TableCell className="text-right"><AmountDisplay amount={alloc.amountDue} showCurrency={false} /></TableCell>
                          <TableCell className="py-2">
                            <Input
                              type="number" min="0" max={alloc.amountDue} step="0.01"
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
              onClick={form.handleSubmit(onSubmit)} disabled={totalApplied <= 0}>
              Record Receipt
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
