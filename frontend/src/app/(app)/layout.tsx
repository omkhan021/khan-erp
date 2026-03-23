'use client'

import * as React from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import {
  LayoutDashboard,
  BookOpen,
  ShoppingCart,
  Users,
  ChevronLeft,
  Menu,
  Bell,
  Building2,
  LogOut,
  User,
  Settings,
  FileText,
  CreditCard,
  TrendingUp,
  BarChart3,
  DollarSign,
  ReceiptText,
  Wallet,
  PiggyBank,
} from 'lucide-react'
import { cn } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth.store'
import { useUiStore } from '@/stores/ui.store'
import { APP_NAME } from '@/lib/constants'
import { getInitials } from '@/lib/utils'
import { Sidebar, type NavItem } from '@/components/ui/sidebar'
import { Button } from '@/components/ui/button'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { ScrollArea } from '@/components/ui/scroll-area'

const navItems: NavItem[] = [
  {
    title: 'Dashboard',
    href: '/dashboard',
    icon: LayoutDashboard,
  },
  {
    title: 'General Ledger',
    icon: BookOpen,
    children: [
      { title: 'Chart of Accounts', href: '/gl/accounts', icon: FileText },
      { title: 'Journal Entries', href: '/gl/journals', icon: ReceiptText },
      { title: 'Budgets', href: '/gl/budgets', icon: PiggyBank },
      {
        title: 'Reports',
        icon: BarChart3,
        children: [
          { title: 'Trial Balance', href: '/gl/reports/trial-balance' },
          { title: 'Profit & Loss', href: '/gl/reports/profit-loss' },
          { title: 'Balance Sheet', href: '/gl/reports/balance-sheet' },
        ],
      },
    ],
  },
  {
    title: 'Accounts Payable',
    icon: ShoppingCart,
    children: [
      { title: 'Suppliers', href: '/ap/suppliers', icon: Users },
      { title: 'Invoices', href: '/ap/invoices', icon: ReceiptText },
      { title: 'Payments', href: '/ap/payments', icon: CreditCard },
      { title: 'Aging Report', href: '/ap/reports/aging', icon: TrendingUp },
    ],
  },
  {
    title: 'Accounts Receivable',
    icon: DollarSign,
    children: [
      { title: 'Customers', href: '/ar/customers', icon: Users },
      { title: 'Invoices', href: '/ar/invoices', icon: ReceiptText },
      { title: 'Receipts', href: '/ar/receipts', icon: Wallet },
      {
        title: 'Reports',
        icon: BarChart3,
        children: [
          { title: 'Aging Report', href: '/ar/reports/aging' },
          { title: 'Statements', href: '/ar/reports/statement' },
        ],
      },
    ],
  },
]

export default function AppLayout({ children }: { children: React.ReactNode }) {
  const router = useRouter()
  const { user, logout } = useAuthStore()
  const { sidebarCollapsed, toggleSidebarCollapsed, sidebarOpen, setSidebarOpen } = useUiStore()

  React.useEffect(() => {
    const token = useAuthStore.getState().token
    if (!token) {
      router.replace('/login')
    }
  }, [router])

  const handleLogout = () => {
    logout()
    router.replace('/login')
  }

  return (
    <TooltipProvider>
      <div className="flex h-screen bg-background overflow-hidden">
        {/* Mobile sidebar overlay */}
        {sidebarOpen && (
          <div
            className="fixed inset-0 z-40 bg-black/60 lg:hidden"
            onClick={() => setSidebarOpen(false)}
          />
        )}

        {/* Sidebar */}
        <aside
          className={cn(
            'flex flex-col border-r bg-card z-50',
            'fixed lg:relative inset-y-0 left-0',
            'transition-all duration-300',
            sidebarCollapsed ? 'w-16' : 'w-64',
            !sidebarOpen && '-translate-x-full lg:translate-x-0'
          )}
        >
          {/* Logo area */}
          <div className={cn(
            'flex h-16 items-center border-b px-4 gap-3 shrink-0',
            sidebarCollapsed && 'justify-center px-2'
          )}>
            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary">
              <Building2 className="h-4 w-4 text-primary-foreground" />
            </div>
            {!sidebarCollapsed && (
              <div className="flex-1 min-w-0">
                <p className="text-sm font-semibold truncate">{APP_NAME}</p>
                <p className="text-xs text-muted-foreground truncate">
                  {user?.fullName ?? user?.username ?? 'User'}
                </p>
              </div>
            )}
          </div>

          {/* Navigation */}
          <ScrollArea className="flex-1 py-2">
            <Sidebar items={navItems} collapsed={sidebarCollapsed} />
          </ScrollArea>

          {/* Collapse toggle */}
          <div className="border-t p-2">
            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  variant="ghost"
                  size="icon"
                  className="w-full h-8"
                  onClick={toggleSidebarCollapsed}
                >
                  <ChevronLeft
                    className={cn(
                      'h-4 w-4 transition-transform',
                      sidebarCollapsed && 'rotate-180'
                    )}
                  />
                </Button>
              </TooltipTrigger>
              <TooltipContent side="right">
                {sidebarCollapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              </TooltipContent>
            </Tooltip>
          </div>
        </aside>

        {/* Main content */}
        <div className="flex flex-1 flex-col overflow-hidden min-w-0">
          {/* Top header */}
          <header className="flex h-16 items-center gap-4 border-b bg-card px-4 lg:px-6 shrink-0">
            <Button
              variant="ghost"
              size="icon"
              className="lg:hidden"
              onClick={() => setSidebarOpen(true)}
            >
              <Menu className="h-5 w-5" />
            </Button>

            <div className="flex-1" />

            {/* Notifications */}
            <Tooltip>
              <TooltipTrigger asChild>
                <Button variant="ghost" size="icon" className="relative">
                  <Bell className="h-5 w-5" />
                </Button>
              </TooltipTrigger>
              <TooltipContent>Notifications</TooltipContent>
            </Tooltip>

            {/* User menu */}
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button variant="ghost" className="relative h-9 w-9 rounded-full">
                  <Avatar className="h-9 w-9">
                    <AvatarFallback className="bg-primary text-primary-foreground text-xs">
                      {user ? getInitials(user.fullName || user.username) : 'U'}
                    </AvatarFallback>
                  </Avatar>
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent className="w-56" align="end" forceMount>
                <DropdownMenuLabel className="font-normal">
                  <div className="flex flex-col space-y-1">
                    <p className="text-sm font-medium leading-none">
                      {user?.fullName ?? user?.username}
                    </p>
                    <p className="text-xs leading-none text-muted-foreground">
                      {user?.email}
                    </p>
                  </div>
                </DropdownMenuLabel>
                <DropdownMenuSeparator />
                <DropdownMenuItem asChild>
                  <Link href="/profile">
                    <User className="mr-2 h-4 w-4" />
                    Profile
                  </Link>
                </DropdownMenuItem>
                <DropdownMenuItem asChild>
                  <Link href="/settings">
                    <Settings className="mr-2 h-4 w-4" />
                    Settings
                  </Link>
                </DropdownMenuItem>
                <DropdownMenuSeparator />
                <DropdownMenuItem
                  className="text-destructive focus:text-destructive"
                  onClick={handleLogout}
                >
                  <LogOut className="mr-2 h-4 w-4" />
                  Sign out
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </header>

          {/* Page content */}
          <main className="flex-1 overflow-auto">
            <div className="container mx-auto p-4 lg:p-6 max-w-[1400px]">
              {children}
            </div>
          </main>
        </div>
      </div>
    </TooltipProvider>
  )
}
