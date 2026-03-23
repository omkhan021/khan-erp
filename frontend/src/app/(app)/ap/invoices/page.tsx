'use client'

import * as React from 'react'
import Link from 'next/link'
import { type ColumnDef, type PaginationState, type SortingState } from '@tanstack/react-table'
import { Plus, Search } from 'lucide-react'
import { useApInvoices } from '@/hooks/ap/useApInvoices'
import { PageHeader } from '@/components/shared/PageHeader'
import { DataTable } from '@/components/shared/DataTable'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { formatDate } from '@/lib/utils'
import type { ApInvoice } from '@/types/ap.types'
import type { InvoiceStatus } from '@/types/common.types'
import { cn } from '@/lib/utils'

const STATUSES: { value: InvoiceStatus | 'ALL'; label: string }[] = [
  { value: 'ALL', label: 'All Statuses' },
  { value: 'DRAFT', label: 'Draft' },
  { value: 'SUBMITTED', label: 'Submitted' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'POSTED', label: 'Posted' },
  { value: 'PAID', label: 'Paid' },
  { value: 'PARTIALLY_PAID', label: 'Partial' },
  { value: 'CANCELLED', label: 'Cancelled' },
]

export default function ApInvoicesPage() {
  const [pagination, setPagination] = React.useState<PaginationState>({ pageIndex: 0, pageSize: 20 })
  const [sorting, setSorting] = React.useState<SortingState>([{ id: 'date', desc: true }])
  const [search, setSearch] = React.useState('')
  const [debouncedSearch, setDebouncedSearch] = React.useState('')
  const [statusFilter, setStatusFilter] = React.useState<InvoiceStatus | 'ALL'>('ALL')

  React.useEffect(() => {
    const t = setTimeout(() => setDebouncedSearch(search), 300)
    return () => clearTimeout(t)
  }, [search])

  const { data, isLoading } = useApInvoices({
    page: pagination.pageIndex + 1,
    pageSize: pagination.pageSize,
    search: debouncedSearch || undefined,
    status: statusFilter !== 'ALL' ? statusFilter : undefined,
    sortBy: sorting[0]?.id,
    sortOrder: sorting[0]?.desc ? 'desc' : 'asc',
  })

  const invoices = Array.isArray(data) ? data : data?.data ?? []
  const total = typeof data === 'object' && !Array.isArray(data) ? data?.total : 0

  const columns: ColumnDef<ApInvoice>[] = [
    {
      accessorKey: 'invoiceNumber',
      header: 'Invoice #',
      cell: ({ row }) => (
        <Link href={`/ap/invoices/${row.original.id}`} className="font-mono text-sm text-primary hover:underline">
          {row.getValue('invoiceNumber')}
        </Link>
      ),
      size: 130,
    },
    {
      id: 'supplier',
      header: 'Supplier',
      cell: ({ row }) => (
        <Link href={`/ap/suppliers/${row.original.supplier?.id}`} className="text-sm hover:text-primary">
          {row.original.supplier?.name ?? '—'}
        </Link>
      ),
    },
    {
      accessorKey: 'date',
      header: 'Invoice Date',
      cell: ({ row }) => <span className="text-sm text-muted-foreground">{formatDate(row.getValue('date'))}</span>,
      size: 110,
    },
    {
      accessorKey: 'dueDate',
      header: 'Due Date',
      cell: ({ row }) => {
        const due = row.original.dueDate
        const overdue = row.original.daysOverdue > 0
        return (
          <span className={cn('text-sm', overdue && 'text-red-600 font-medium')}>
            {formatDate(due)}
            {overdue && ` (${row.original.daysOverdue}d overdue)`}
          </span>
        )
      },
      size: 140,
    },
    {
      accessorKey: 'total',
      header: 'Total',
      cell: ({ row }) => <AmountDisplay amount={row.getValue('total')} showCurrency={false} className="text-sm" />,
      size: 120,
    },
    {
      accessorKey: 'amountDue',
      header: 'Amount Due',
      cell: ({ row }) => <AmountDisplay amount={row.getValue('amountDue')} showCurrency={false} className="text-sm font-medium" />,
      size: 120,
    },
    {
      accessorKey: 'status',
      header: 'Status',
      cell: ({ row }) => <StatusBadge status={row.getValue('status')} />,
      size: 100,
    },
  ]

  return (
    <div className="space-y-6">
      <PageHeader
        title="AP Invoices"
        description="Manage supplier invoices"
        breadcrumbs={[
          { label: 'Accounts Payable', href: '/ap/invoices' },
          { label: 'Invoices' },
        ]}
        actions={
          <Button asChild size="sm">
            <Link href="/ap/invoices/new"><Plus className="h-4 w-4" />New Invoice</Link>
          </Button>
        }
      />

      <div className="flex flex-wrap gap-3">
        <div className="relative flex-1 max-w-xs">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input placeholder="Search invoices..." value={search} onChange={(e) => setSearch(e.target.value)} className="pl-9" />
        </div>
        <Select value={statusFilter} onValueChange={(v) => setStatusFilter(v as InvoiceStatus | 'ALL')}>
          <SelectTrigger className="w-[160px]"><SelectValue /></SelectTrigger>
          <SelectContent>
            {STATUSES.map((s) => <SelectItem key={s.value} value={s.value}>{s.label}</SelectItem>)}
          </SelectContent>
        </Select>
      </div>

      <DataTable
        columns={columns}
        data={invoices}
        isLoading={isLoading}
        totalRows={total}
        pagination={pagination}
        onPaginationChange={setPagination}
        sorting={sorting}
        onSortingChange={setSorting}
        manualPagination
        manualSorting
        emptyMessage="No invoices found."
      />
    </div>
  )
}
