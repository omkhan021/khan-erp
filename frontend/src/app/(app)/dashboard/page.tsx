'use client'

import * as React from 'react'
import Link from 'next/link'
import { useQuery } from '@tanstack/react-query'
import {
  DollarSign,
  TrendingUp,
  TrendingDown,
  Users,
  ShoppingCart,
  Plus,
  FileText,
  CreditCard,
  ReceiptText,
} from 'lucide-react'
import {
  BarChart,
  Bar,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Legend,
} from 'recharts'
import api from '@/lib/api'
import { API_ROUTES } from '@/lib/constants'
import { formatCurrency, formatDate, formatNumber } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth.store'
import { StatCard } from '@/components/shared/StatCard'
import { StatusBadge } from '@/components/shared/StatusBadge'
import { PageHeader } from '@/components/shared/PageHeader'
import { AmountDisplay } from '@/components/shared/AmountDisplay'
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

interface DashboardData {
  kpis: {
    totalRevenueYTD: number
    totalExpensesYTD: number
    netProfit: number
    outstandingReceivables: number
    outstandingPayables: number
    revenueTrend: number
    expensesTrend: number
    profitTrend: number
  }
  revenueVsExpenses: Array<{
    month: string
    revenue: number
    expenses: number
  }>
  cashFlowTrend: Array<{
    month: string
    inflow: number
    outflow: number
    net: number
  }>
  recentJournals: Array<{
    id: number
    journalNumber: string
    date: string
    description: string
    totalDebit: number
    status: string
  }>
  topCustomers: Array<{
    id: number
    name: string
    balance: number
    invoiceCount: number
  }>
}

export default function DashboardPage() {
  const { user } = useAuthStore()

  const { data, isLoading } = useQuery({
    queryKey: ['dashboard'],
    queryFn: () => api.get<DashboardData>(API_ROUTES.DASHBOARD) as unknown as DashboardData,
  })

  const kpis = data?.kpis
  const revenueChartData = data?.revenueVsExpenses ?? []
  const cashFlowData = data?.cashFlowTrend ?? []
  const recentJournals = data?.recentJournals ?? []
  const topCustomers = data?.topCustomers ?? []

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title={`Welcome back, ${user?.firstName ?? user?.username ?? 'User'}`}
        description={`Here is what is happening with your business today — ${formatDate(new Date(), 'EEEE, dd MMMM yyyy')}`}
        actions={
          <div className="flex gap-2">
            <Button asChild size="sm" variant="outline">
              <Link href="/gl/journals/new">
                <Plus className="h-4 w-4" />
                New Journal
              </Link>
            </Button>
            <Button asChild size="sm">
              <Link href="/ar/invoices/new">
                <Plus className="h-4 w-4" />
                New Invoice
              </Link>
            </Button>
          </div>
        }
      />

      {/* KPI Cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
        <StatCard
          title="Total Revenue (YTD)"
          value={kpis ? formatCurrency(kpis.totalRevenueYTD) : '—'}
          icon={TrendingUp}
          trend={kpis?.revenueTrend}
          trendLabel="vs last year"
          variant="green"
          isLoading={isLoading}
        />
        <StatCard
          title="Total Expenses (YTD)"
          value={kpis ? formatCurrency(kpis.totalExpensesYTD) : '—'}
          icon={TrendingDown}
          trend={kpis?.expensesTrend}
          trendLabel="vs last year"
          variant="red"
          isLoading={isLoading}
        />
        <StatCard
          title="Net Profit"
          value={kpis ? formatCurrency(kpis.netProfit) : '—'}
          icon={DollarSign}
          trend={kpis?.profitTrend}
          trendLabel="vs last year"
          variant={kpis && kpis.netProfit >= 0 ? 'blue' : 'red'}
          isLoading={isLoading}
        />
        <StatCard
          title="Outstanding Receivables"
          value={kpis ? formatCurrency(kpis.outstandingReceivables) : '—'}
          icon={Users}
          description="Total amount owed by customers"
          variant="yellow"
          isLoading={isLoading}
        />
        <StatCard
          title="Outstanding Payables"
          value={kpis ? formatCurrency(kpis.outstandingPayables) : '—'}
          icon={ShoppingCart}
          description="Total amount owed to suppliers"
          variant="purple"
          isLoading={isLoading}
        />
      </div>

      {/* Charts row */}
      <div className="grid gap-4 lg:grid-cols-2">
        {/* Revenue vs Expenses Chart */}
        <Card>
          <CardHeader>
            <CardTitle>Revenue vs Expenses</CardTitle>
            <CardDescription>Monthly comparison for current fiscal year</CardDescription>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <Skeleton className="h-64 w-full" />
            ) : (
              <ResponsiveContainer width="100%" height={260}>
                <BarChart data={revenueChartData} margin={{ top: 5, right: 10, left: 10, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
                  <XAxis
                    dataKey="month"
                    tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                    axisLine={false}
                    tickLine={false}
                  />
                  <YAxis
                    tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                    axisLine={false}
                    tickLine={false}
                    tickFormatter={(v) => formatNumber(v / 1000) + 'K'}
                  />
                  <Tooltip
                    formatter={(value: number) => [formatCurrency(value), '']}
                    contentStyle={{
                      backgroundColor: 'hsl(var(--card))',
                      border: '1px solid hsl(var(--border))',
                      borderRadius: '8px',
                    }}
                  />
                  <Legend />
                  <Bar dataKey="revenue" name="Revenue" fill="hsl(var(--primary))" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="expenses" name="Expenses" fill="hsl(var(--destructive))" radius={[4, 4, 0, 0]} opacity={0.8} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        {/* Cash Flow Trend */}
        <Card>
          <CardHeader>
            <CardTitle>Cash Flow Trend</CardTitle>
            <CardDescription>Net cash flow over time</CardDescription>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <Skeleton className="h-64 w-full" />
            ) : (
              <ResponsiveContainer width="100%" height={260}>
                <LineChart data={cashFlowData} margin={{ top: 5, right: 10, left: 10, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
                  <XAxis
                    dataKey="month"
                    tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                    axisLine={false}
                    tickLine={false}
                  />
                  <YAxis
                    tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                    axisLine={false}
                    tickLine={false}
                    tickFormatter={(v) => formatNumber(v / 1000) + 'K'}
                  />
                  <Tooltip
                    formatter={(value: number) => [formatCurrency(value), '']}
                    contentStyle={{
                      backgroundColor: 'hsl(var(--card))',
                      border: '1px solid hsl(var(--border))',
                      borderRadius: '8px',
                    }}
                  />
                  <Legend />
                  <Line
                    type="monotone"
                    dataKey="inflow"
                    name="Inflow"
                    stroke="hsl(160, 60%, 45%)"
                    strokeWidth={2}
                    dot={{ r: 3 }}
                    activeDot={{ r: 5 }}
                  />
                  <Line
                    type="monotone"
                    dataKey="outflow"
                    name="Outflow"
                    stroke="hsl(var(--destructive))"
                    strokeWidth={2}
                    dot={{ r: 3 }}
                    activeDot={{ r: 5 }}
                  />
                  <Line
                    type="monotone"
                    dataKey="net"
                    name="Net"
                    stroke="hsl(var(--primary))"
                    strokeWidth={2.5}
                    dot={{ r: 3 }}
                    activeDot={{ r: 5 }}
                    strokeDasharray="4 2"
                  />
                </LineChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Bottom row: Recent Journals + Top Customers */}
      <div className="grid gap-4 lg:grid-cols-2">
        {/* Recent Journal Entries */}
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-3">
            <div>
              <CardTitle className="text-base">Recent Journal Entries</CardTitle>
              <CardDescription>Last 5 journal entries</CardDescription>
            </div>
            <Button asChild variant="ghost" size="sm">
              <Link href="/gl/journals">View all</Link>
            </Button>
          </CardHeader>
          <CardContent className="p-0">
            {isLoading ? (
              <div className="p-4 space-y-2">
                {Array.from({ length: 5 }).map((_, i) => (
                  <Skeleton key={i} className="h-10 w-full" />
                ))}
              </div>
            ) : recentJournals.length === 0 ? (
              <p className="text-sm text-muted-foreground text-center py-8">No journal entries yet.</p>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Journal #</TableHead>
                    <TableHead>Date</TableHead>
                    <TableHead>Description</TableHead>
                    <TableHead className="text-right">Amount</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {recentJournals.map((journal) => (
                    <TableRow key={journal.id}>
                      <TableCell>
                        <Link
                          href={`/gl/journals/${journal.id}`}
                          className="text-primary hover:underline font-mono text-xs"
                        >
                          {journal.journalNumber}
                        </Link>
                      </TableCell>
                      <TableCell className="text-xs text-muted-foreground">
                        {formatDate(journal.date)}
                      </TableCell>
                      <TableCell className="max-w-[120px] truncate text-sm">
                        {journal.description}
                      </TableCell>
                      <TableCell className="text-right">
                        <AmountDisplay amount={journal.totalDebit} showCurrency={false} />
                      </TableCell>
                      <TableCell>
                        <StatusBadge status={journal.status} />
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>

        {/* Top Customers */}
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-3">
            <div>
              <CardTitle className="text-base">Top Customers by Balance</CardTitle>
              <CardDescription>Highest outstanding receivables</CardDescription>
            </div>
            <Button asChild variant="ghost" size="sm">
              <Link href="/ar/customers">View all</Link>
            </Button>
          </CardHeader>
          <CardContent className="p-0">
            {isLoading ? (
              <div className="p-4 space-y-2">
                {Array.from({ length: 5 }).map((_, i) => (
                  <Skeleton key={i} className="h-10 w-full" />
                ))}
              </div>
            ) : topCustomers.length === 0 ? (
              <p className="text-sm text-muted-foreground text-center py-8">No customers yet.</p>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Customer</TableHead>
                    <TableHead className="text-right">Invoices</TableHead>
                    <TableHead className="text-right">Balance</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {topCustomers.map((customer) => (
                    <TableRow key={customer.id}>
                      <TableCell>
                        <Link
                          href={`/ar/customers/${customer.id}`}
                          className="text-primary hover:underline text-sm font-medium"
                        >
                          {customer.name}
                        </Link>
                      </TableCell>
                      <TableCell className="text-right text-sm">
                        {customer.invoiceCount}
                      </TableCell>
                      <TableCell className="text-right">
                        <AmountDisplay amount={customer.balance} />
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Quick Actions */}
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Quick Actions</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="flex flex-wrap gap-3">
            <Button asChild variant="outline" size="sm">
              <Link href="/gl/journals/new">
                <FileText className="h-4 w-4" />
                New Journal Entry
              </Link>
            </Button>
            <Button asChild variant="outline" size="sm">
              <Link href="/ar/invoices/new">
                <ReceiptText className="h-4 w-4" />
                New AR Invoice
              </Link>
            </Button>
            <Button asChild variant="outline" size="sm">
              <Link href="/ap/invoices/new">
                <ReceiptText className="h-4 w-4" />
                New AP Invoice
              </Link>
            </Button>
            <Button asChild variant="outline" size="sm">
              <Link href="/ar/receipts/new">
                <CreditCard className="h-4 w-4" />
                Record Receipt
              </Link>
            </Button>
            <Button asChild variant="outline" size="sm">
              <Link href="/ap/payments/new">
                <CreditCard className="h-4 w-4" />
                Record Payment
              </Link>
            </Button>
            <Button asChild variant="outline" size="sm">
              <Link href="/gl/reports/trial-balance">
                <TrendingUp className="h-4 w-4" />
                Trial Balance
              </Link>
            </Button>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
