'use client'

import * as React from 'react'
import Link from 'next/link'
import { type ColumnDef, type PaginationState, type SortingState } from '@tanstack/react-table'
import { Plus, Search } from 'lucide-react'
import { useApPayments } from '@/hooks/ap/useApPayments'
import { PageHeader } from '@/components/shared/PageHeader'
import { DataTable } from '@/components/shared/DataTable'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { formatDate } from '@/lib/utils'
import type { ApPayment } from '@/types/ap.types'

export default function ApPaymentsPage() {
  const [pagination, setPagination] = React.useState<PaginationState>({ pageIndex: 0, pageSize: 20 })
  const [sorting, setSorting] = React.useState<SortingState>([{ id: 'date', desc: true }])
  const [search, setSearch] = React.useState('')
  const [debouncedSearch, setDebouncedSearch] = React.useState('')

  React.useEffect(() => {
    const t = setTimeout(() => setDebouncedSearch(search), 300)
    return () => clearTimeout(t)
  }, [search])

  const { data, isLoading } = useApPayments({
    page: pagination.pageIndex + 1,
    pageSize: pagination.pageSize,
    search: debouncedSearch || undefined,
    sortBy: sorting[0]?.id,
    sortOrder: sorting[0]?.desc ? 'desc' : 'asc',
  })

  const payments = Array.isArray(data) ? data : data?.data ?? []
  const total = typeof data === 'object' && !Array.isArray(data) ? data?.total : 0

  const columns: ColumnDef<ApPayment>[] = [
    {
      accessorKey: 'paymentNumber',
      header: 'Payment #',
      cell: ({ row }) => <span className="font-mono text-sm">{row.getValue('paymentNumber')}</span>,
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
      header: 'Date',
      cell: ({ row }) => <span className="text-sm text-muted-foreground">{formatDate(row.getValue('date'))}</span>,
      size: 110,
    },
    {
      accessorKey: 'totalAmount',
      header: 'Amount',
      cell: ({ row }) => <AmountDisplay amount={row.getValue('totalAmount')} showCurrency={false} className="text-sm font-medium" />,
      size: 130,
    },
    {
      accessorKey: 'reference',
      header: 'Reference',
      cell: ({ row }) => <span className="text-sm text-muted-foreground">{row.getValue('reference') || '—'}</span>,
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
        title="AP Payments"
        description="Manage supplier payments"
        breadcrumbs={[
          { label: 'Accounts Payable', href: '/ap/invoices' },
          { label: 'Payments' },
        ]}
        actions={
          <Button asChild size="sm">
            <Link href="/ap/payments/new"><Plus className="h-4 w-4" />New Payment</Link>
          </Button>
        }
      />

      <div className="flex gap-3">
        <div className="relative flex-1 max-w-xs">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input placeholder="Search payments..." value={search} onChange={(e) => setSearch(e.target.value)} className="pl-9" />
        </div>
      </div>

      <DataTable
        columns={columns}
        data={payments}
        isLoading={isLoading}
        totalRows={total}
        pagination={pagination}
        onPaginationChange={setPagination}
        sorting={sorting}
        onSortingChange={setSorting}
        manualPagination
        manualSorting
        emptyMessage="No payments found."
      />
    </div>
  )
}
