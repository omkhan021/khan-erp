'use client'

import * as React from 'react'
import { type ColumnDef, type PaginationState, type SortingState } from '@tanstack/react-table'
import { Plus, Search, RefreshCw, Pencil } from 'lucide-react'
import Link from 'next/link'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useAccounts, useCreateAccount, useUpdateAccount } from '@/hooks/gl/useGlAccounts'
import { PageHeader } from '@/components/shared/PageHeader'
import { DataTable } from '@/components/shared/DataTable'
import { FormDialog } from '@/components/shared/FormDialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Badge } from '@/components/ui/badge'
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
import { Switch } from '@/components/ui/switch'
import { ACCOUNT_TYPES, NORMAL_BALANCES } from '@/lib/constants'
import type { GlAccount, AccountType, NormalBalance, CreateGlAccountRequest } from '@/types/gl.types'

const accountSchema = z.object({
  code: z.string().min(1, 'Account code is required').max(20),
  name: z.string().min(1, 'Account name is required').max(200),
  accountType: z.enum(['ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE']),
  normalBalance: z.enum(['DEBIT', 'CREDIT']),
  parentId: z.number().nullable().optional(),
  isActive: z.boolean().default(true),
  allowDirectPosting: z.boolean().default(true),
  isControlAccount: z.boolean().default(false),
  description: z.string().optional(),
})

type AccountFormValues = z.infer<typeof accountSchema>

const ACCOUNT_TYPE_COLORS: Record<AccountType, string> = {
  ASSET: 'bg-blue-100 text-blue-700',
  LIABILITY: 'bg-red-100 text-red-700',
  EQUITY: 'bg-purple-100 text-purple-700',
  REVENUE: 'bg-green-100 text-green-700',
  EXPENSE: 'bg-orange-100 text-orange-700',
}

export default function AccountsPage() {
  const [pagination, setPagination] = React.useState<PaginationState>({ pageIndex: 0, pageSize: 20 })
  const [sorting, setSorting] = React.useState<SortingState>([])
  const [search, setSearch] = React.useState('')
  const [debouncedSearch, setDebouncedSearch] = React.useState('')
  const [typeFilter, setTypeFilter] = React.useState<string>('ALL')
  const [createOpen, setCreateOpen] = React.useState(false)
  const [editAccount, setEditAccount] = React.useState<GlAccount | null>(null)

  React.useEffect(() => {
    const timer = setTimeout(() => setDebouncedSearch(search), 300)
    return () => clearTimeout(timer)
  }, [search])

  const { data, isLoading, refetch } = useAccounts({
    page: pagination.pageIndex + 1,
    pageSize: pagination.pageSize,
    search: debouncedSearch || undefined,
    accountType: typeFilter !== 'ALL' ? typeFilter : undefined,
    sortBy: sorting[0]?.id,
    sortOrder: sorting[0]?.desc ? 'desc' : 'asc',
  })

  const createMutation = useCreateAccount()
  const updateMutation = useUpdateAccount()

  const accounts = Array.isArray(data) ? data : data?.data ?? []
  const total = typeof data === 'object' && !Array.isArray(data) ? data?.total : 0

  const form = useForm<AccountFormValues>({
    resolver: zodResolver(accountSchema),
    defaultValues: {
      code: '',
      name: '',
      accountType: 'ASSET',
      normalBalance: 'DEBIT',
      parentId: null,
      isActive: true,
      allowDirectPosting: true,
      isControlAccount: false,
      description: '',
    },
  })

  const openCreate = () => {
    form.reset()
    setEditAccount(null)
    setCreateOpen(true)
  }

  const openEdit = (account: GlAccount) => {
    setEditAccount(account)
    form.reset({
      code: account.code,
      name: account.name,
      accountType: account.accountType,
      normalBalance: account.normalBalance,
      parentId: account.parentId,
      isActive: account.isActive,
      allowDirectPosting: account.allowDirectPosting,
      isControlAccount: account.isControlAccount,
      description: account.description,
    })
    setCreateOpen(true)
  }

  const onSubmit = async (values: AccountFormValues) => {
    const payload: CreateGlAccountRequest = {
      code: values.code,
      name: values.name,
      accountType: values.accountType as AccountType,
      normalBalance: values.normalBalance as NormalBalance,
      parentId: values.parentId,
      isActive: values.isActive,
      allowDirectPosting: values.allowDirectPosting,
      isControlAccount: values.isControlAccount,
      description: values.description,
    }
    if (editAccount) {
      await updateMutation.mutateAsync({ id: editAccount.id, data: payload })
    } else {
      await createMutation.mutateAsync(payload)
    }
    setCreateOpen(false)
  }

  const columns: ColumnDef<GlAccount>[] = [
    {
      accessorKey: 'code',
      header: 'Code',
      cell: ({ row }) => (
        <Link
          href={`/gl/accounts/${row.original.id}`}
          className="font-mono text-sm text-primary hover:underline"
        >
          {row.getValue('code')}
        </Link>
      ),
      size: 100,
    },
    {
      accessorKey: 'name',
      header: 'Name',
      cell: ({ row }) => (
        <span
          style={{ paddingLeft: `${(row.original.level - 1) * 16}px` }}
          className="block text-sm"
        >
          {row.getValue('name')}
        </span>
      ),
    },
    {
      accessorKey: 'accountType',
      header: 'Type',
      cell: ({ row }) => {
        const type = row.getValue('accountType') as AccountType
        return (
          <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${ACCOUNT_TYPE_COLORS[type]}`}>
            {type}
          </span>
        )
      },
      size: 100,
    },
    {
      accessorKey: 'normalBalance',
      header: 'Normal Balance',
      size: 120,
    },
    {
      accessorKey: 'level',
      header: 'Level',
      size: 70,
    },
    {
      accessorKey: 'isActive',
      header: 'Active',
      cell: ({ row }) => (
        <Badge variant={row.getValue('isActive') ? 'success' : 'secondary'}>
          {row.getValue('isActive') ? 'Active' : 'Inactive'}
        </Badge>
      ),
      size: 80,
    },
    {
      id: 'actions',
      header: '',
      cell: ({ row }) => (
        <Button
          variant="ghost"
          size="icon"
          className="h-8 w-8"
          onClick={() => openEdit(row.original)}
        >
          <Pencil className="h-3.5 w-3.5" />
        </Button>
      ),
      size: 50,
    },
  ]

  return (
    <div className="space-y-6">
      <PageHeader
        title="Chart of Accounts"
        description="Manage your general ledger account structure"
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/accounts' },
          { label: 'Accounts' },
        ]}
        actions={
          <Button size="sm" onClick={openCreate}>
            <Plus className="h-4 w-4" />
            New Account
          </Button>
        }
      />

      {/* Filters */}
      <div className="flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[200px] max-w-sm">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder="Search by code or name..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-9"
          />
        </div>
        <Select value={typeFilter} onValueChange={setTypeFilter}>
          <SelectTrigger className="w-[160px]">
            <SelectValue placeholder="All Types" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="ALL">All Types</SelectItem>
            {ACCOUNT_TYPES.map((t) => (
              <SelectItem key={t.value} value={t.value}>{t.label}</SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Button variant="outline" size="icon" onClick={() => refetch()}>
          <RefreshCw className="h-4 w-4" />
        </Button>
      </div>

      <DataTable
        columns={columns}
        data={accounts}
        isLoading={isLoading}
        totalRows={total}
        pagination={pagination}
        onPaginationChange={setPagination}
        sorting={sorting}
        onSortingChange={setSorting}
        manualPagination
        manualSorting
        emptyMessage="No accounts found. Create your first account to get started."
      />

      <FormDialog
        open={createOpen}
        onOpenChange={setCreateOpen}
        title={editAccount ? 'Edit Account' : 'Create Account'}
        description="Fill in the account details below."
        onSubmit={form.handleSubmit(onSubmit)}
        submitLabel={editAccount ? 'Update' : 'Create'}
        isSubmitting={createMutation.isPending || updateMutation.isPending}
      >
        <Form {...form}>
          <div className="grid grid-cols-2 gap-4">
            <FormField
              control={form.control}
              name="code"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>Account Code</FormLabel>
                  <FormControl><Input placeholder="e.g. 1001" {...field} /></FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            <FormField
              control={form.control}
              name="name"
              render={({ field }) => (
                <FormItem className="col-span-2">
                  <FormLabel>Account Name</FormLabel>
                  <FormControl><Input placeholder="e.g. Cash and Cash Equivalents" {...field} /></FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            <FormField
              control={form.control}
              name="accountType"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>Account Type</FormLabel>
                  <Select value={field.value} onValueChange={field.onChange}>
                    <FormControl>
                      <SelectTrigger><SelectValue /></SelectTrigger>
                    </FormControl>
                    <SelectContent>
                      {ACCOUNT_TYPES.map((t) => (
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
              name="normalBalance"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>Normal Balance</FormLabel>
                  <Select value={field.value} onValueChange={field.onChange}>
                    <FormControl>
                      <SelectTrigger><SelectValue /></SelectTrigger>
                    </FormControl>
                    <SelectContent>
                      {NORMAL_BALANCES.map((t) => (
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
              name="description"
              render={({ field }) => (
                <FormItem className="col-span-2">
                  <FormLabel>Description</FormLabel>
                  <FormControl><Input placeholder="Optional description" {...field} /></FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            <FormField
              control={form.control}
              name="isActive"
              render={({ field }) => (
                <FormItem className="flex items-center gap-3 space-y-0">
                  <FormControl>
                    <Switch checked={field.value} onCheckedChange={field.onChange} />
                  </FormControl>
                  <FormLabel>Active</FormLabel>
                </FormItem>
              )}
            />
            <FormField
              control={form.control}
              name="allowDirectPosting"
              render={({ field }) => (
                <FormItem className="flex items-center gap-3 space-y-0">
                  <FormControl>
                    <Switch checked={field.value} onCheckedChange={field.onChange} />
                  </FormControl>
                  <FormLabel>Allow Direct Posting</FormLabel>
                </FormItem>
              )}
            />
          </div>
        </Form>
      </FormDialog>
    </div>
  )
}
