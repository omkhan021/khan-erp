'use client'

import * as React from 'react'
import Link from 'next/link'
import { type ColumnDef, type PaginationState, type SortingState } from '@tanstack/react-table'
import { Plus, Search, RefreshCw, Send } from 'lucide-react'
import { useJournals, usePostJournal } from '@/hooks/gl/useGlJournals'
import { PageHeader } from '@/components/shared/PageHeader'
import { DataTable } from '@/components/shared/DataTable'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { DatePicker } from '@/components/shared/DatePicker'
import { ConfirmDialog } from '@/components/shared/ConfirmDialog'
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
import { JOURNAL_TYPES } from '@/lib/constants'
import type { GlJournal } from '@/types/gl.types'
import type { JournalStatus } from '@/types/common.types'

const JOURNAL_STATUSES: { value: JournalStatus | 'ALL'; label: string }[] = [
  { value: 'ALL', label: 'All Statuses' },
  { value: 'DRAFT', label: 'Draft' },
  { value: 'SUBMITTED', label: 'Submitted' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'POSTED', label: 'Posted' },
  { value: 'CANCELLED', label: 'Cancelled' },
  { value: 'REVERSED', label: 'Reversed' },
]

export default function JournalsPage() {
  const [pagination, setPagination] = React.useState<PaginationState>({ pageIndex: 0, pageSize: 20 })
  const [sorting, setSorting] = React.useState<SortingState>([{ id: 'date', desc: true }])
  const [search, setSearch] = React.useState('')
  const [debouncedSearch, setDebouncedSearch] = React.useState('')
  const [statusFilter, setStatusFilter] = React.useState<JournalStatus | 'ALL'>('ALL')
  const [typeFilter, setTypeFilter] = React.useState('ALL')
  const [fromDate, setFromDate] = React.useState<string | undefined>()
  const [toDate, setToDate] = React.useState<string | undefined>()
  const [postId, setPostId] = React.useState<number | null>(null)

  React.useEffect(() => {
    const timer = setTimeout(() => setDebouncedSearch(search), 300)
    return () => clearTimeout(timer)
  }, [search])

  const { data, isLoading, refetch } = useJournals({
    page: pagination.pageIndex + 1,
    pageSize: pagination.pageSize,
    search: debouncedSearch || undefined,
    status: statusFilter !== 'ALL' ? statusFilter : undefined,
    type: typeFilter !== 'ALL' ? typeFilter : undefined,
    fromDate,
    toDate,
    sortBy: sorting[0]?.id,
    sortOrder: sorting[0]?.desc ? 'desc' : 'asc',
  })

  const postMutation = usePostJournal()

  const journals = Array.isArray(data) ? data : data?.data ?? []
  const total = typeof data === 'object' && !Array.isArray(data) ? data?.total : 0

  const columns: ColumnDef<GlJournal>[] = [
    {
      accessorKey: 'journalNumber',
      header: 'Journal #',
      cell: ({ row }) => (
        <Link
          href={`/gl/journals/${row.original.id}`}
          className="font-mono text-sm text-primary hover:underline"
        >
          {row.getValue('journalNumber')}
        </Link>
      ),
      size: 130,
    },
    {
      accessorKey: 'date',
      header: 'Date',
      cell: ({ row }) => (
        <span className="text-sm text-muted-foreground">{formatDate(row.getValue('date'))}</span>
      ),
      size: 110,
    },
    {
      accessorKey: 'type',
      header: 'Type',
      cell: ({ row }) => (
        <span className="text-xs font-medium">{row.getValue('type')}</span>
      ),
      size: 90,
    },
    {
      accessorKey: 'description',
      header: 'Description',
      cell: ({ row }) => (
        <span className="text-sm">{row.getValue('description')}</span>
      ),
    },
    {
      accessorKey: 'totalDebit',
      header: 'Total Dr',
      cell: ({ row }) => (
        <AmountDisplay amount={row.getValue('totalDebit')} showCurrency={false} className="text-sm" />
      ),
      size: 120,
    },
    {
      accessorKey: 'totalCredit',
      header: 'Total Cr',
      cell: ({ row }) => (
        <AmountDisplay amount={row.getValue('totalCredit')} showCurrency={false} className="text-sm" />
      ),
      size: 120,
    },
    {
      accessorKey: 'status',
      header: 'Status',
      cell: ({ row }) => <StatusBadge status={row.getValue('status')} />,
      size: 100,
    },
    {
      id: 'actions',
      header: '',
      cell: ({ row }) => {
        const status = row.original.status
        if (status === 'APPROVED') {
          return (
            <Button
              size="sm"
              variant="ghost"
              className="h-7 text-xs"
              onClick={() => setPostId(row.original.id)}
            >
              <Send className="h-3 w-3 mr-1" />
              Post
            </Button>
          )
        }
        return null
      },
      size: 80,
    },
  ]

  return (
    <div className="space-y-6">
      <PageHeader
        title="Journal Entries"
        description="View and manage all general ledger journal entries"
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/accounts' },
          { label: 'Journal Entries' },
        ]}
        actions={
          <Button asChild size="sm">
            <Link href="/gl/journals/new">
              <Plus className="h-4 w-4" />
              New Journal
            </Link>
          </Button>
        }
      />

      {/* Filters */}
      <div className="flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[200px] max-w-xs">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder="Search journals..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-9"
          />
        </div>
        <Select value={typeFilter} onValueChange={setTypeFilter}>
          <SelectTrigger className="w-[140px]">
            <SelectValue placeholder="All Types" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="ALL">All Types</SelectItem>
            {JOURNAL_TYPES.map((t) => (
              <SelectItem key={t.value} value={t.value}>{t.label}</SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Select
          value={statusFilter}
          onValueChange={(v) => setStatusFilter(v as JournalStatus | 'ALL')}
        >
          <SelectTrigger className="w-[150px]">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {JOURNAL_STATUSES.map((s) => (
              <SelectItem key={s.value} value={s.value}>{s.label}</SelectItem>
            ))}
          </SelectContent>
        </Select>
        <DatePicker
          value={fromDate}
          onChange={setFromDate}
          placeholder="From date"
          className="w-[150px]"
        />
        <DatePicker
          value={toDate}
          onChange={setToDate}
          placeholder="To date"
          className="w-[150px]"
        />
        <Button variant="outline" size="icon" onClick={() => refetch()}>
          <RefreshCw className="h-4 w-4" />
        </Button>
      </div>

      <DataTable
        columns={columns}
        data={journals}
        isLoading={isLoading}
        totalRows={total}
        pagination={pagination}
        onPaginationChange={setPagination}
        sorting={sorting}
        onSortingChange={setSorting}
        manualPagination
        manualSorting
        emptyMessage="No journal entries found."
      />

      <ConfirmDialog
        open={postId !== null}
        onOpenChange={(open) => !open && setPostId(null)}
        title="Post Journal Entry"
        description="Are you sure you want to post this journal entry? This action will update account balances and cannot be easily undone."
        confirmLabel="Post"
        onConfirm={async () => {
          if (postId !== null) {
            await postMutation.mutateAsync(postId)
            setPostId(null)
          }
        }}
        isLoading={postMutation.isPending}
      />
    </div>
  )
}
