'use client'

import * as React from 'react'
import { useRouter } from 'next/navigation'
import { useFieldArray, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Plus, Trash2 } from 'lucide-react'
import { format } from 'date-fns'
import { useCreateApInvoice } from '@/hooks/ap/useApInvoices'
import { useSuppliers } from '@/hooks/ap/useSuppliers'
import { PageHeader } from '@/components/shared/PageHeader'
import { PeriodSelector } from '@/components/shared/PeriodSelector'
import { DatePicker } from '@/components/shared/DatePicker'
import { AccountPicker } from '@/components/shared/AccountPicker'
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
import { formatNumber } from '@/lib/utils'

const lineSchema = z.object({
  description: z.string().min(1, 'Required'),
  quantity: z.coerce.number().min(0).default(1),
  unitPrice: z.coerce.number().min(0).default(0),
  discount: z.coerce.number().min(0).max(100).default(0),
  taxRate: z.coerce.number().min(0).default(0),
  glAccountId: z.number().nullable(),
})

const invoiceSchema = z.object({
  supplierId: z.number({ required_error: 'Supplier is required' }),
  supplierInvoiceNumber: z.string().optional(),
  date: z.string().min(1, 'Date is required'),
  dueDate: z.string().min(1, 'Due date is required'),
  currencyId: z.number().default(1),
  exchangeRate: z.coerce.number().min(0).default(1),
  periodId: z.number().nullable(),
  description: z.string().optional(),
  reference: z.string().optional(),
  lines: z.array(lineSchema).min(1, 'At least 1 line is required'),
})

type InvoiceFormValues = z.infer<typeof invoiceSchema>

export default function NewApInvoicePage() {
  const router = useRouter()
  const createMutation = useCreateApInvoice()
  const { data: suppliersData } = useSuppliers({ pageSize: 100, isActive: true })
  const suppliers = Array.isArray(suppliersData) ? suppliersData : suppliersData?.data ?? []

  const form = useForm<InvoiceFormValues>({
    resolver: zodResolver(invoiceSchema),
    defaultValues: {
      supplierId: undefined,
      date: format(new Date(), 'yyyy-MM-dd'),
      dueDate: format(new Date(), 'yyyy-MM-dd'),
      currencyId: 1,
      exchangeRate: 1,
      periodId: null,
      lines: [{ description: '', quantity: 1, unitPrice: 0, discount: 0, taxRate: 0, glAccountId: null }],
    },
  })

  const { fields, append, remove } = useFieldArray({ control: form.control, name: 'lines' })
  const lines = form.watch('lines')

  const subtotal = lines.reduce((sum, l) => {
    const lineTotal = (Number(l.quantity) || 0) * (Number(l.unitPrice) || 0)
    const discounted = lineTotal * (1 - (Number(l.discount) || 0) / 100)
    return sum + discounted
  }, 0)

  const taxTotal = lines.reduce((sum, l) => {
    const lineTotal = (Number(l.quantity) || 0) * (Number(l.unitPrice) || 0)
    const discounted = lineTotal * (1 - (Number(l.discount) || 0) / 100)
    return sum + discounted * (Number(l.taxRate) || 0) / 100
  }, 0)

  const total = subtotal + taxTotal

  const onSubmit = async (values: InvoiceFormValues) => {
    await createMutation.mutateAsync({
      supplierId: values.supplierId,
      supplierInvoiceNumber: values.supplierInvoiceNumber,
      date: values.date,
      dueDate: values.dueDate,
      currencyId: values.currencyId,
      exchangeRate: values.exchangeRate,
      periodId: values.periodId!,
      description: values.description,
      reference: values.reference,
      lines: values.lines.map((l, i) => ({
        description: l.description,
        quantity: Number(l.quantity),
        unitPrice: Number(l.unitPrice),
        discount: Number(l.discount),
        taxRate: Number(l.taxRate),
        glAccountId: l.glAccountId!,
        lineOrder: i + 1,
      })),
    })
    router.push('/ap/invoices')
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="New AP Invoice"
        description="Enter a supplier invoice"
        breadcrumbs={[
          { label: 'Accounts Payable', href: '/ap/invoices' },
          { label: 'Invoices', href: '/ap/invoices' },
          { label: 'New' },
        ]}
      />

      <Form {...form}>
        <form className="space-y-6">
          <Card>
            <CardHeader><CardTitle className="text-base">Invoice Header</CardTitle></CardHeader>
            <CardContent>
              <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
                <FormField
                  control={form.control}
                  name="supplierId"
                  render={({ field }) => (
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
                  )}
                />
                <FormField control={form.control} name="supplierInvoiceNumber" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Supplier Invoice #</FormLabel>
                    <FormControl><Input placeholder="Supplier's invoice number" {...field} /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="date" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Invoice Date</FormLabel>
                    <FormControl><DatePicker value={field.value} onChange={field.onChange} /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="dueDate" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Due Date</FormLabel>
                    <FormControl><DatePicker value={field.value} onChange={field.onChange} /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="periodId" render={({ field }) => (
                  <FormItem>
                    <FormLabel>Period</FormLabel>
                    <FormControl>
                      <PeriodSelector value={field.value ?? undefined} onChange={field.onChange} />
                    </FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
                <FormField control={form.control} name="description" render={({ field }) => (
                  <FormItem className="col-span-2">
                    <FormLabel>Description</FormLabel>
                    <FormControl><Input placeholder="Invoice description" {...field} /></FormControl>
                    <FormMessage />
                  </FormItem>
                )} />
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-3">
              <CardTitle className="text-base">Invoice Lines</CardTitle>
              <Button type="button" variant="outline" size="sm"
                onClick={() => append({ description: '', quantity: 1, unitPrice: 0, discount: 0, taxRate: 0, glAccountId: null })}>
                <Plus className="h-4 w-4" />Add Line
              </Button>
            </CardHeader>
            <CardContent className="p-0">
              <div className="overflow-x-auto">
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead style={{ minWidth: 200 }}>Description</TableHead>
                      <TableHead style={{ width: 90 }}>Qty</TableHead>
                      <TableHead style={{ width: 120 }}>Unit Price</TableHead>
                      <TableHead style={{ width: 90 }}>Disc %</TableHead>
                      <TableHead style={{ width: 90 }}>Tax %</TableHead>
                      <TableHead style={{ minWidth: 240 }}>GL Account</TableHead>
                      <TableHead className="text-right" style={{ width: 120 }}>Line Total</TableHead>
                      <TableHead style={{ width: 50 }}></TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {fields.map((field, index) => {
                      const l = lines[index]
                      const lineTotal = (Number(l?.quantity) || 0) * (Number(l?.unitPrice) || 0) * (1 - (Number(l?.discount) || 0) / 100)
                      return (
                        <TableRow key={field.id}>
                          <TableCell className="py-2">
                            <FormField control={form.control} name={`lines.${index}.description`}
                              render={({ field: f }) => <Input placeholder="Description" {...f} />} />
                          </TableCell>
                          <TableCell className="py-2">
                            <FormField control={form.control} name={`lines.${index}.quantity`}
                              render={({ field: f }) => <Input type="number" min="0" step="0.001" {...f} />} />
                          </TableCell>
                          <TableCell className="py-2">
                            <FormField control={form.control} name={`lines.${index}.unitPrice`}
                              render={({ field: f }) => <Input type="number" min="0" step="0.01" className="text-right" {...f} />} />
                          </TableCell>
                          <TableCell className="py-2">
                            <FormField control={form.control} name={`lines.${index}.discount`}
                              render={({ field: f }) => <Input type="number" min="0" max="100" step="0.01" {...f} />} />
                          </TableCell>
                          <TableCell className="py-2">
                            <FormField control={form.control} name={`lines.${index}.taxRate`}
                              render={({ field: f }) => <Input type="number" min="0" max="100" step="0.01" {...f} />} />
                          </TableCell>
                          <TableCell className="py-2">
                            <FormField control={form.control} name={`lines.${index}.glAccountId`}
                              render={({ field: f }) => (
                                <AccountPicker value={f.value} onChange={f.onChange} accountType="EXPENSE" />
                              )} />
                          </TableCell>
                          <TableCell className="text-right font-mono text-sm py-2">
                            {formatNumber(lineTotal)}
                          </TableCell>
                          <TableCell className="py-2">
                            <Button type="button" variant="ghost" size="icon" className="h-8 w-8"
                              onClick={() => fields.length > 1 && remove(index)}
                              disabled={fields.length <= 1}>
                              <Trash2 className="h-3.5 w-3.5" />
                            </Button>
                          </TableCell>
                        </TableRow>
                      )
                    })}
                    <TableRow className="bg-muted/30">
                      <TableCell colSpan={6} className="text-right text-sm font-medium">Subtotal</TableCell>
                      <TableCell className="text-right font-mono text-sm">{formatNumber(subtotal)}</TableCell>
                      <TableCell />
                    </TableRow>
                    <TableRow className="bg-muted/30">
                      <TableCell colSpan={6} className="text-right text-sm font-medium">Tax</TableCell>
                      <TableCell className="text-right font-mono text-sm">{formatNumber(taxTotal)}</TableCell>
                      <TableCell />
                    </TableRow>
                    <TableRow className="bg-muted/50 font-bold">
                      <TableCell colSpan={6} className="text-right text-sm">TOTAL</TableCell>
                      <TableCell className="text-right font-mono text-base">{formatNumber(total)}</TableCell>
                      <TableCell />
                    </TableRow>
                  </TableBody>
                </Table>
              </div>
            </CardContent>
          </Card>

          <div className="flex items-center justify-end gap-3">
            <Button type="button" variant="outline" onClick={() => router.back()}>Cancel</Button>
            <Button type="button" loading={createMutation.isPending}
              onClick={form.handleSubmit(onSubmit)}>
              Save Invoice
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
