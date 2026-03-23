'use client'

import * as React from 'react'
import { useRouter } from 'next/navigation'
import { useFieldArray, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Plus, Trash2, AlertCircle } from 'lucide-react'
import { format } from 'date-fns'
import { useCreateJournal } from '@/hooks/gl/useGlJournals'
import { PageHeader } from '@/components/shared/PageHeader'
import { AccountPicker } from '@/components/shared/AccountPicker'
import { PeriodSelector } from '@/components/shared/PeriodSelector'
import { DatePicker } from '@/components/shared/DatePicker'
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
import { Alert, AlertDescription } from '@/components/ui/alert'
import { cn, formatNumber } from '@/lib/utils'
import { JOURNAL_TYPES } from '@/lib/constants'

const lineSchema = z.object({
  accountId: z.number({ required_error: 'Account is required' }).nullable(),
  description: z.string().default(''),
  debit: z.coerce.number().min(0).default(0),
  credit: z.coerce.number().min(0).default(0),
})

const journalSchema = z.object({
  date: z.string().min(1, 'Date is required'),
  type: z.enum(['GENERAL', 'SALES', 'PURCHASE', 'CASH', 'BANK', 'ADJUSTMENT', 'OPENING', 'CLOSING']),
  description: z.string().min(1, 'Description is required'),
  reference: z.string().optional(),
  currencyId: z.number().default(1),
  exchangeRate: z.coerce.number().min(0).default(1),
  periodId: z.number({ required_error: 'Period is required' }).nullable(),
  lines: z.array(lineSchema).min(2, 'At least 2 lines are required'),
})

type JournalFormValues = z.infer<typeof journalSchema>

export default function NewJournalPage() {
  const router = useRouter()
  const createMutation = useCreateJournal()

  const form = useForm<JournalFormValues>({
    resolver: zodResolver(journalSchema),
    defaultValues: {
      date: format(new Date(), 'yyyy-MM-dd'),
      type: 'GENERAL',
      description: '',
      reference: '',
      currencyId: 1,
      exchangeRate: 1,
      periodId: null,
      lines: [
        { accountId: null, description: '', debit: 0, credit: 0 },
        { accountId: null, description: '', debit: 0, credit: 0 },
      ],
    },
  })

  const { fields, append, remove } = useFieldArray({
    control: form.control,
    name: 'lines',
  })

  const lines = form.watch('lines')

  const totalDebit = lines.reduce((sum, l) => sum + (Number(l.debit) || 0), 0)
  const totalCredit = lines.reduce((sum, l) => sum + (Number(l.credit) || 0), 0)
  const difference = Math.abs(totalDebit - totalCredit)
  const isBalanced = difference < 0.001

  const onSubmit = async (values: JournalFormValues, action: 'draft' | 'submit') => {
    const validLines = values.lines.filter((l) => l.accountId !== null)
    await createMutation.mutateAsync({
      date: values.date,
      type: values.type,
      description: values.description,
      reference: values.reference,
      currencyId: values.currencyId,
      exchangeRate: values.exchangeRate,
      periodId: values.periodId!,
      lines: validLines.map((l, i) => ({
        accountId: l.accountId!,
        description: l.description,
        debit: Number(l.debit),
        credit: Number(l.credit),
        lineOrder: i + 1,
      })),
    })
    router.push('/gl/journals')
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="New Journal Entry"
        description="Create a general ledger journal entry"
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/journals' },
          { label: 'Journals', href: '/gl/journals' },
          { label: 'New' },
        ]}
      />

      <Form {...form}>
        <form className="space-y-6">
          {/* Header */}
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Journal Header</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
                <FormField
                  control={form.control}
                  name="date"
                  render={({ field }) => (
                    <FormItem>
                      <FormLabel>Date</FormLabel>
                      <FormControl>
                        <DatePicker value={field.value} onChange={field.onChange} />
                      </FormControl>
                      <FormMessage />
                    </FormItem>
                  )}
                />
                <FormField
                  control={form.control}
                  name="type"
                  render={({ field }) => (
                    <FormItem>
                      <FormLabel>Journal Type</FormLabel>
                      <Select value={field.value} onValueChange={field.onChange}>
                        <FormControl>
                          <SelectTrigger><SelectValue /></SelectTrigger>
                        </FormControl>
                        <SelectContent>
                          {JOURNAL_TYPES.map((t) => (
                            <SelectItem key={t.value} value={t.value}>{t.label}</SelectItem>
                          ))}
                        </SelectContent>
                      </Select>
                      <FormMessage />
                    </FormItem>
                  )}
                />
                <FormField
                  control={form.control}
                  name="periodId"
                  render={({ field }) => (
                    <FormItem>
                      <FormLabel>Period</FormLabel>
                      <FormControl>
                        <PeriodSelector
                          value={field.value ?? undefined}
                          onChange={field.onChange}
                          placeholder="Select period"
                        />
                      </FormControl>
                      <FormMessage />
                    </FormItem>
                  )}
                />
                <FormField
                  control={form.control}
                  name="description"
                  render={({ field }) => (
                    <FormItem className="col-span-2">
                      <FormLabel>Description</FormLabel>
                      <FormControl>
                        <Input placeholder="Enter journal description" {...field} />
                      </FormControl>
                      <FormMessage />
                    </FormItem>
                  )}
                />
                <FormField
                  control={form.control}
                  name="reference"
                  render={({ field }) => (
                    <FormItem>
                      <FormLabel>Reference</FormLabel>
                      <FormControl>
                        <Input placeholder="e.g. INV-001" {...field} />
                      </FormControl>
                      <FormMessage />
                    </FormItem>
                  )}
                />
                <FormField
                  control={form.control}
                  name="exchangeRate"
                  render={({ field }) => (
                    <FormItem>
                      <FormLabel>Exchange Rate</FormLabel>
                      <FormControl>
                        <Input type="number" step="0.0001" min="0" {...field} />
                      </FormControl>
                      <FormMessage />
                    </FormItem>
                  )}
                />
              </div>
            </CardContent>
          </Card>

          {/* Lines */}
          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-3">
              <CardTitle className="text-base">Journal Lines</CardTitle>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() =>
                  append({ accountId: null, description: '', debit: 0, credit: 0 })
                }
              >
                <Plus className="h-4 w-4" />
                Add Line
              </Button>
            </CardHeader>
            <CardContent className="p-0">
              <div className="overflow-x-auto">
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead style={{ minWidth: 280 }}>Account</TableHead>
                      <TableHead style={{ minWidth: 200 }}>Description</TableHead>
                      <TableHead className="text-right" style={{ width: 140 }}>Debit</TableHead>
                      <TableHead className="text-right" style={{ width: 140 }}>Credit</TableHead>
                      <TableHead style={{ width: 50 }}></TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {fields.map((field, index) => (
                      <TableRow key={field.id}>
                        <TableCell className="py-2">
                          <FormField
                            control={form.control}
                            name={`lines.${index}.accountId`}
                            render={({ field: f }) => (
                              <FormItem className="space-y-0">
                                <FormControl>
                                  <AccountPicker
                                    value={f.value}
                                    onChange={f.onChange}
                                    placeholder="Select account"
                                    allowDirectPostingOnly
                                  />
                                </FormControl>
                                <FormMessage />
                              </FormItem>
                            )}
                          />
                        </TableCell>
                        <TableCell className="py-2">
                          <FormField
                            control={form.control}
                            name={`lines.${index}.description`}
                            render={({ field: f }) => (
                              <Input
                                placeholder="Line description"
                                {...f}
                                onKeyDown={(e) => {
                                  if (e.key === 'Tab' && !e.shiftKey && index === fields.length - 1) {
                                    e.preventDefault()
                                    append({ accountId: null, description: '', debit: 0, credit: 0 })
                                  }
                                }}
                              />
                            )}
                          />
                        </TableCell>
                        <TableCell className="py-2">
                          <FormField
                            control={form.control}
                            name={`lines.${index}.debit`}
                            render={({ field: f }) => (
                              <Input
                                type="number"
                                step="0.01"
                                min="0"
                                className="text-right"
                                {...f}
                                onChange={(e) => {
                                  f.onChange(e)
                                  if (Number(e.target.value) > 0) {
                                    form.setValue(`lines.${index}.credit`, 0)
                                  }
                                }}
                              />
                            )}
                          />
                        </TableCell>
                        <TableCell className="py-2">
                          <FormField
                            control={form.control}
                            name={`lines.${index}.credit`}
                            render={({ field: f }) => (
                              <Input
                                type="number"
                                step="0.01"
                                min="0"
                                className="text-right"
                                {...f}
                                onChange={(e) => {
                                  f.onChange(e)
                                  if (Number(e.target.value) > 0) {
                                    form.setValue(`lines.${index}.debit`, 0)
                                  }
                                }}
                              />
                            )}
                          />
                        </TableCell>
                        <TableCell className="py-2">
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            className="h-8 w-8 text-muted-foreground hover:text-destructive"
                            onClick={() => fields.length > 2 && remove(index)}
                            disabled={fields.length <= 2}
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </Button>
                        </TableCell>
                      </TableRow>
                    ))}
                    {/* Totals row */}
                    <TableRow className="bg-muted/50 font-semibold">
                      <TableCell colSpan={2} className="text-right text-sm">
                        Totals
                      </TableCell>
                      <TableCell className="text-right font-mono text-sm">
                        {formatNumber(totalDebit)}
                      </TableCell>
                      <TableCell className={cn(
                        'text-right font-mono text-sm',
                        !isBalanced && 'text-destructive'
                      )}>
                        {formatNumber(totalCredit)}
                      </TableCell>
                      <TableCell />
                    </TableRow>
                  </TableBody>
                </Table>
              </div>

              {!isBalanced && totalDebit > 0 && (
                <div className="p-4">
                  <Alert variant="destructive">
                    <AlertCircle className="h-4 w-4" />
                    <AlertDescription>
                      Journal is not balanced. Difference: {formatNumber(difference)}
                    </AlertDescription>
                  </Alert>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Actions */}
          <div className="flex items-center justify-end gap-3">
            <Button
              type="button"
              variant="outline"
              onClick={() => router.back()}
            >
              Cancel
            </Button>
            <Button
              type="button"
              variant="secondary"
              loading={createMutation.isPending}
              onClick={form.handleSubmit((v) => onSubmit(v, 'draft'))}
            >
              Save as Draft
            </Button>
            <Button
              type="button"
              loading={createMutation.isPending}
              disabled={!isBalanced}
              onClick={form.handleSubmit((v) => onSubmit(v, 'submit'))}
            >
              Submit for Approval
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
