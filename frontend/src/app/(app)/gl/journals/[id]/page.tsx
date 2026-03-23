'use client'

import * as React from 'react'
import { useParams } from 'next/navigation'
import Link from 'next/link'
import {
  useJournal,
  usePostJournal,
  useApproveJournal,
  useReverseJournal,
  useVoidJournal,
} from '@/hooks/gl/useGlJournals'
import { PageHeader } from '@/components/shared/PageHeader'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { AuditTrail } from '@/components/shared/AuditTrail'
import { ConfirmDialog } from '@/components/shared/ConfirmDialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { Separator } from '@/components/ui/separator'
import { formatDate, formatNumber } from '@/lib/utils'
import { CheckCircle2, Send, RotateCcw, XCircle } from 'lucide-react'

export default function JournalDetailPage() {
  const params = useParams()
  const id = Number(params.id)
  const [action, setAction] = React.useState<'approve' | 'post' | 'reverse' | 'void' | null>(null)

  const { data: journal, isLoading } = useJournal(id)
  const approveMutation = useApproveJournal()
  const postMutation = usePostJournal()
  const reverseMutation = useReverseJournal()
  const voidMutation = useVoidJournal()

  if (isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-20 w-full" />
        <Skeleton className="h-48 w-full" />
        <Skeleton className="h-64 w-full" />
      </div>
    )
  }

  if (!journal) {
    return (
      <div className="text-center py-12">
        <p className="text-muted-foreground">Journal entry not found.</p>
        <Link href="/gl/journals" className="text-primary hover:underline mt-2 inline-block">
          Back to journals
        </Link>
      </div>
    )
  }

  const canApprove = journal.status === 'SUBMITTED'
  const canPost = journal.status === 'APPROVED'
  const canReverse = journal.status === 'POSTED'
  const canVoid = ['DRAFT', 'SUBMITTED'].includes(journal.status)

  const handleAction = async () => {
    if (!action) return
    if (action === 'approve') await approveMutation.mutateAsync(id)
    if (action === 'post') await postMutation.mutateAsync(id)
    if (action === 'reverse') await reverseMutation.mutateAsync({ id, date: new Date().toISOString().split('T')[0] })
    if (action === 'void') await voidMutation.mutateAsync(id)
    setAction(null)
  }

  const isProcessing =
    approveMutation.isPending ||
    postMutation.isPending ||
    reverseMutation.isPending ||
    voidMutation.isPending

  const totalDebit = journal.lines.reduce((s, l) => s + l.debit, 0)
  const totalCredit = journal.lines.reduce((s, l) => s + l.credit, 0)

  return (
    <div className="space-y-6">
      <PageHeader
        title={journal.journalNumber}
        description={journal.description}
        breadcrumbs={[
          { label: 'General Ledger', href: '/gl/journals' },
          { label: 'Journals', href: '/gl/journals' },
          { label: journal.journalNumber },
        ]}
        actions={
          <div className="flex gap-2">
            <StatusBadge status={journal.status} />
            {canApprove && (
              <Button size="sm" variant="outline" onClick={() => setAction('approve')}>
                <CheckCircle2 className="h-4 w-4" />
                Approve
              </Button>
            )}
            {canPost && (
              <Button size="sm" onClick={() => setAction('post')}>
                <Send className="h-4 w-4" />
                Post
              </Button>
            )}
            {canReverse && (
              <Button size="sm" variant="outline" onClick={() => setAction('reverse')}>
                <RotateCcw className="h-4 w-4" />
                Reverse
              </Button>
            )}
            {canVoid && (
              <Button size="sm" variant="destructive" onClick={() => setAction('void')}>
                <XCircle className="h-4 w-4" />
                Void
              </Button>
            )}
          </div>
        }
      />

      <Tabs defaultValue="details">
        <TabsList>
          <TabsTrigger value="details">Details</TabsTrigger>
          <TabsTrigger value="audit">Audit Trail</TabsTrigger>
        </TabsList>

        <TabsContent value="details" className="space-y-4 mt-4">
          {/* Header info */}
          <Card>
            <CardContent className="pt-6">
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-x-8 gap-y-3 text-sm">
                <div>
                  <p className="text-muted-foreground text-xs mb-1">Date</p>
                  <p className="font-medium">{formatDate(journal.date)}</p>
                </div>
                <div>
                  <p className="text-muted-foreground text-xs mb-1">Type</p>
                  <p className="font-medium">{journal.type}</p>
                </div>
                <div>
                  <p className="text-muted-foreground text-xs mb-1">Period</p>
                  <p className="font-medium">{journal.period?.name ?? '—'}</p>
                </div>
                <div>
                  <p className="text-muted-foreground text-xs mb-1">Reference</p>
                  <p className="font-medium">{journal.reference || '—'}</p>
                </div>
                <div>
                  <p className="text-muted-foreground text-xs mb-1">Currency</p>
                  <p className="font-medium">{journal.currency?.code ?? '—'}</p>
                </div>
                <div>
                  <p className="text-muted-foreground text-xs mb-1">Exchange Rate</p>
                  <p className="font-medium">{journal.exchangeRate}</p>
                </div>
                <div>
                  <p className="text-muted-foreground text-xs mb-1">Created By</p>
                  <p className="font-medium">{journal.createdBy}</p>
                </div>
                {journal.postedAt && (
                  <div>
                    <p className="text-muted-foreground text-xs mb-1">Posted At</p>
                    <p className="font-medium">{formatDate(journal.postedAt)}</p>
                  </div>
                )}
              </div>
            </CardContent>
          </Card>

          {/* Lines */}
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Journal Lines</CardTitle>
            </CardHeader>
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>#</TableHead>
                    <TableHead>Account</TableHead>
                    <TableHead>Description</TableHead>
                    <TableHead className="text-right">Debit</TableHead>
                    <TableHead className="text-right">Credit</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {journal.lines.map((line, i) => (
                    <TableRow key={line.id ?? i}>
                      <TableCell className="text-muted-foreground text-xs">{i + 1}</TableCell>
                      <TableCell>
                        {line.account ? (
                          <Link
                            href={`/gl/accounts/${line.account.id}`}
                            className="text-primary hover:underline text-sm font-mono"
                          >
                            {line.account.code} – {line.account.name}
                          </Link>
                        ) : '—'}
                      </TableCell>
                      <TableCell className="text-sm">{line.description}</TableCell>
                      <TableCell className="text-right">
                        {line.debit > 0 ? (
                          <AmountDisplay amount={line.debit} showCurrency={false} />
                        ) : '—'}
                      </TableCell>
                      <TableCell className="text-right">
                        {line.credit > 0 ? (
                          <AmountDisplay amount={line.credit} showCurrency={false} />
                        ) : '—'}
                      </TableCell>
                    </TableRow>
                  ))}
                  <TableRow className="bg-muted/50 font-semibold">
                    <TableCell colSpan={3} className="text-right text-sm">Totals</TableCell>
                    <TableCell className="text-right font-mono text-sm">
                      {formatNumber(totalDebit)}
                    </TableCell>
                    <TableCell className="text-right font-mono text-sm">
                      {formatNumber(totalCredit)}
                    </TableCell>
                  </TableRow>
                </TableBody>
              </Table>
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="audit" className="mt-4">
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Audit Trail</CardTitle>
            </CardHeader>
            <CardContent>
              <AuditTrail entries={[]} />
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>

      <ConfirmDialog
        open={action !== null}
        onOpenChange={(open) => !open && setAction(null)}
        title={
          action === 'approve' ? 'Approve Journal' :
          action === 'post' ? 'Post Journal' :
          action === 'reverse' ? 'Reverse Journal' :
          'Void Journal'
        }
        description={
          action === 'approve' ? 'Are you sure you want to approve this journal entry?' :
          action === 'post' ? 'Posting will update account balances permanently. Continue?' :
          action === 'reverse' ? 'This will create a reversal journal entry. Continue?' :
          'Voiding this journal cannot be undone. Are you sure?'
        }
        confirmLabel={
          action === 'approve' ? 'Approve' :
          action === 'post' ? 'Post' :
          action === 'reverse' ? 'Reverse' :
          'Void'
        }
        variant={action === 'void' ? 'destructive' : 'default'}
        onConfirm={handleAction}
        isLoading={isProcessing}
      />
    </div>
  )
}
