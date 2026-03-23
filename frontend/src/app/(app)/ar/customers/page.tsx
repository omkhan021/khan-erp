'use client'

import * as React from 'react'
import Link from 'next/link'
import { type ColumnDef, type PaginationState, type SortingState } from '@tanstack/react-table'
import { Plus, Search } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useCustomers, useCreateCustomer } from '@/hooks/ar/useCustomers'
import { PageHeader } from '@/components/shared/PageHeader'
import { DataTable } from '@/components/shared/DataTable'
import { FormDialog } from '@/components/shared/FormDialog'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Badge } from '@/components/ui/badge'
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import type { Customer } from '@/types/ar.types'

const customerSchema = z.object({
  code: z.string().min(1, 'Code is required'),
  name: z.string().min(1, 'Name is required'),
  email: z.string().email().optional().or(z.literal('')),
  phone: z.string().optional(),
  address: z.string().optional(),
  city: z.string().optional(),
  country: z.string().optional(),
  currencyId: z.number().default(1),
  paymentTerms: z.coerce.number().min(0).default(30),
  creditLimit: z.coerce.number().min(0).default(0),
  taxId: z.string().optional(),
  contactPerson: z.string().optional(),
  notes: z.string().optional(),
})

type CustomerFormValues = z.infer<typeof customerSchema>

export default function CustomersPage() {
  const [pagination, setPagination] = React.useState<PaginationState>({ pageIndex: 0, pageSize: 20 })
  const [sorting, setSorting] = React.useState<SortingState>([])
  const [search, setSearch] = React.useState('')
  const [debouncedSearch, setDebouncedSearch] = React.useState('')
  const [createOpen, setCreateOpen] = React.useState(false)

  React.useEffect(() => {
    const t = setTimeout(() => setDebouncedSearch(search), 300)
    return () => clearTimeout(t)
  }, [search])

  const { data, isLoading } = useCustomers({
    page: pagination.pageIndex + 1,
    pageSize: pagination.pageSize,
    search: debouncedSearch || undefined,
    sortBy: sorting[0]?.id,
    sortOrder: sorting[0]?.desc ? 'desc' : 'asc',
  })

  const createMutation = useCreateCustomer()
  const customers = Array.isArray(data) ? data : data?.data ?? []
  const total = typeof data === 'object' && !Array.isArray(data) ? data?.total : 0

  const form = useForm<CustomerFormValues>({
    resolver: zodResolver(customerSchema),
    defaultValues: { code: '', name: '', currencyId: 1, paymentTerms: 30, creditLimit: 0 },
  })

  const onSubmit = async (values: CustomerFormValues) => {
    await createMutation.mutateAsync({
      code: values.code,
      name: values.name,
      email: values.email || undefined,
      phone: values.phone,
      address: values.address,
      city: values.city,
      country: values.country,
      currencyId: values.currencyId,
      paymentTerms: values.paymentTerms,
      creditLimit: values.creditLimit,
      taxId: values.taxId,
      contactPerson: values.contactPerson,
      notes: values.notes,
    })
    setCreateOpen(false)
    form.reset()
  }

  const columns: ColumnDef<Customer>[] = [
    {
      accessorKey: 'code',
      header: 'Code',
      cell: ({ row }) => (
        <Link href={`/ar/customers/${row.original.id}`} className="font-mono text-sm text-primary hover:underline">
          {row.getValue('code')}
        </Link>
      ),
      size: 100,
    },
    {
      accessorKey: 'name',
      header: 'Name',
      cell: ({ row }) => (
        <Link href={`/ar/customers/${row.original.id}`} className="text-sm font-medium hover:text-primary">
          {row.getValue('name')}
        </Link>
      ),
    },
    {
      accessorKey: 'email',
      header: 'Email',
      cell: ({ row }) => <span className="text-sm text-muted-foreground">{row.getValue('email') || '—'}</span>,
    },
    {
      accessorKey: 'phone',
      header: 'Phone',
      cell: ({ row }) => <span className="text-sm">{row.getValue('phone') || '—'}</span>,
      size: 130,
    },
    {
      accessorKey: 'paymentTerms',
      header: 'Terms',
      cell: ({ row }) => <span className="text-sm">{row.getValue('paymentTerms')} days</span>,
      size: 90,
    },
    {
      accessorKey: 'creditLimit',
      header: 'Credit Limit',
      cell: ({ row }) => <AmountDisplay amount={row.getValue('creditLimit')} className="text-sm" />,
      size: 120,
    },
    {
      accessorKey: 'currentBalance',
      header: 'Balance',
      cell: ({ row }) => <AmountDisplay amount={row.getValue('currentBalance')} className="text-sm font-medium" />,
      size: 130,
    },
    {
      accessorKey: 'isActive',
      header: 'Status',
      cell: ({ row }) => (
        <Badge variant={row.getValue('isActive') ? 'success' : 'secondary'}>
          {row.getValue('isActive') ? 'Active' : 'Inactive'}
        </Badge>
      ),
      size: 80,
    },
  ]

  return (
    <div className="space-y-6">
      <PageHeader
        title="Customers"
        description="Manage customer master records"
        breadcrumbs={[
          { label: 'Accounts Receivable', href: '/ar/invoices' },
          { label: 'Customers' },
        ]}
        actions={
          <Button size="sm" onClick={() => setCreateOpen(true)}>
            <Plus className="h-4 w-4" />New Customer
          </Button>
        }
      />

      <div className="flex gap-3">
        <div className="relative flex-1 max-w-sm">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input placeholder="Search customers..." value={search} onChange={(e) => setSearch(e.target.value)} className="pl-9" />
        </div>
      </div>

      <DataTable
        columns={columns}
        data={customers}
        isLoading={isLoading}
        totalRows={total}
        pagination={pagination}
        onPaginationChange={setPagination}
        sorting={sorting}
        onSortingChange={setSorting}
        manualPagination
        manualSorting
        emptyMessage="No customers found."
      />

      <FormDialog
        open={createOpen}
        onOpenChange={setCreateOpen}
        title="Create Customer"
        onSubmit={form.handleSubmit(onSubmit)}
        isSubmitting={createMutation.isPending}
      >
        <Form {...form}>
          <div className="grid grid-cols-2 gap-4">
            <FormField control={form.control} name="code" render={({ field }) => (
              <FormItem><FormLabel>Customer Code</FormLabel><FormControl><Input placeholder="e.g. CUST-001" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
            <FormField control={form.control} name="name" render={({ field }) => (
              <FormItem className="col-span-2"><FormLabel>Name</FormLabel><FormControl><Input placeholder="Customer name" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
            <FormField control={form.control} name="email" render={({ field }) => (
              <FormItem><FormLabel>Email</FormLabel><FormControl><Input type="email" placeholder="email@customer.com" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
            <FormField control={form.control} name="phone" render={({ field }) => (
              <FormItem><FormLabel>Phone</FormLabel><FormControl><Input placeholder="+92 300 1234567" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
            <FormField control={form.control} name="paymentTerms" render={({ field }) => (
              <FormItem><FormLabel>Payment Terms (days)</FormLabel><FormControl><Input type="number" min="0" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
            <FormField control={form.control} name="creditLimit" render={({ field }) => (
              <FormItem><FormLabel>Credit Limit</FormLabel><FormControl><Input type="number" min="0" step="0.01" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
            <FormField control={form.control} name="city" render={({ field }) => (
              <FormItem><FormLabel>City</FormLabel><FormControl><Input placeholder="City" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
            <FormField control={form.control} name="taxId" render={({ field }) => (
              <FormItem><FormLabel>Tax ID / NTN</FormLabel><FormControl><Input placeholder="Tax identification" {...field} /></FormControl><FormMessage /></FormItem>
            )} />
          </div>
        </Form>
      </FormDialog>
    </div>
  )
}
