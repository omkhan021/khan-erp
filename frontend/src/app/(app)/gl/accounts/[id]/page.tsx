'use client'

import * as React from 'react'
import { useParams } from 'next/navigation'
import Link from 'next/link'
import { useAccount } from '@/hooks/gl/useGlAccounts'
import { useJournals } from '@/hooks/gl/useGlJournals'
import { PageHeader } from '@/components/shared/PageHeader'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Separator } from '@/components/ui/separator'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { formatDate, formatCurrency } from '@/lib/utils'

export default function AccountDetailPage() {
  const params = useParams()
  const id = Number(params.id)

  const { data: account, isLoading } = useAccount(id)
  const { data: journalsData } = useJournals({ pageSize: 10, page: 1 })
  const journals = Array.isArray(journalsData) ? journalsData : journalsData?.data ?? []

  if (isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-20 w-full" />
        <div className="grid grid-cols-4 gap-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-24" />
          ))}
        </div>
        <Skeleton className="h-64 w-full" />
      </div>
    )
  }

  if (!account) {
    return (
      <div className="text-center py-12">
        <p className="text-muted-foreground">Account not found.</p>
        <Link href="/gl/accounts" className="text-primary hover:underline mt-2 inline-block">
          Back to accounts
        </Link>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title={`${account.code} – ${account.name}`}
        description={account.description || `${account.accountType} account`}
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/accounts' },
          { label: 'Accounts', href: '/gl/accounts' },
          { label: account.code },
        ]}
      />

      {/* Account info cards */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Account Type</p>
            <p className="font-semibold">{account.accountType}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Normal Balance</p>
            <p className="font-semibold">{account.normalBalance}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Current Balance</p>
            <AmountDisplay amount={account.currentBalance} className="text-lg font-bold" />
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4">
            <p className="text-xs text-muted-foreground mb-1">Status</p>
            <Badge variant={account.isActive ? 'success' : 'secondary'}>
              {account.isActive ? 'Active' : 'Inactive'}
            </Badge>
          </CardContent>
        </Card>
      </div>

      {/* Account details */}
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Account Details</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-2 gap-x-8 gap-y-3 text-sm">
            <div>
              <span className="text-muted-foreground">Full Code:</span>
              <span className="ml-2 font-mono">{account.code}</span>
            </div>
            <div>
              <span className="text-muted-foreground">Level:</span>
              <span className="ml-2">{account.level}</span>
            </div>
            <div>
              <span className="text-muted-foreground">Parent Account:</span>
              <span className="ml-2">
                {account.parent ? (
                  <Link href={`/gl/accounts/${account.parent.id}`} className="text-primary hover:underline">
                    {account.parent.code} – {account.parent.name}
                  </Link>
                ) : '—'}
              </span>
            </div>
            <div>
              <span className="text-muted-foreground">Control Account:</span>
              <span className="ml-2">{account.isControlAccount ? 'Yes' : 'No'}</span>
            </div>
            <div>
              <span className="text-muted-foreground">Direct Posting:</span>
              <span className="ml-2">{account.allowDirectPosting ? 'Allowed' : 'Not Allowed'}</span>
            </div>
            <div>
              <span className="text-muted-foreground">Opening Balance:</span>
              <span className="ml-2">
                <AmountDisplay amount={account.openingBalance} />
              </span>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Recent Transactions */}
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Recent Journal Entries</CardTitle>
        </CardHeader>
        <CardContent className="p-0">
          {journals.length === 0 ? (
            <p className="text-sm text-muted-foreground text-center py-8">
              No journal entries found for this account.
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Journal #</TableHead>
                  <TableHead>Date</TableHead>
                  <TableHead>Description</TableHead>
                  <TableHead className="text-right">Debit</TableHead>
                  <TableHead className="text-right">Credit</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {journals.slice(0, 10).map((journal: Record<string, unknown>) => (
                  <TableRow key={journal.id as number}>
                    <TableCell>
                      <Link
                        href={`/gl/journals/${journal.id}`}
                        className="font-mono text-xs text-primary hover:underline"
                      >
                        {journal.journalNumber as string}
                      </Link>
                    </TableCell>
                    <TableCell className="text-xs text-muted-foreground">
                      {formatDate(journal.date as string)}
                    </TableCell>
                    <TableCell className="text-sm">{journal.description as string}</TableCell>
                    <TableCell className="text-right">
                      <AmountDisplay amount={journal.totalDebit as number} showCurrency={false} />
                    </TableCell>
                    <TableCell className="text-right">
                      <AmountDisplay amount={journal.totalCredit as number} showCurrency={false} />
                    </TableCell>
                    <TableCell>
                      <StatusBadge status={journal.status as string} />
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
