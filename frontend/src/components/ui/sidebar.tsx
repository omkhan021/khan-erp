'use client'

import * as React from 'react'
import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { ChevronDown, ChevronRight } from 'lucide-react'
import { cn } from '@/lib/utils'
import { ScrollArea } from '@/components/ui/scroll-area'

export interface NavItem {
  title: string
  href?: string
  icon?: React.ComponentType<{ className?: string }>
  children?: NavItem[]
  badge?: string | number
}

interface SidebarProps {
  items: NavItem[]
  collapsed?: boolean
  className?: string
}

function NavItemComponent({
  item,
  collapsed,
  depth = 0,
}: {
  item: NavItem
  collapsed?: boolean
  depth?: number
}) {
  const pathname = usePathname()
  const [open, setOpen] = React.useState(() => {
    if (!item.children) return false
    return item.children.some(
      (child) => child.href && pathname.startsWith(child.href)
    )
  })

  const isActive = item.href
    ? pathname === item.href || pathname.startsWith(item.href + '/')
    : false

  if (item.children) {
    return (
      <div>
        <button
          onClick={() => setOpen(!open)}
          className={cn(
            'flex w-full items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors',
            'hover:bg-accent hover:text-accent-foreground',
            open && 'bg-accent/50',
            depth > 0 && 'pl-6'
          )}
        >
          {item.icon && (
            <item.icon className={cn('h-4 w-4 shrink-0', collapsed && 'mx-auto')} />
          )}
          {!collapsed && (
            <>
              <span className="flex-1 text-left">{item.title}</span>
              {open ? (
                <ChevronDown className="h-3.5 w-3.5 shrink-0" />
              ) : (
                <ChevronRight className="h-3.5 w-3.5 shrink-0" />
              )}
            </>
          )}
        </button>
        {!collapsed && open && (
          <div className="mt-1 ml-3 border-l pl-3 space-y-1">
            {item.children.map((child) => (
              <NavItemComponent key={child.title} item={child} depth={depth + 1} />
            ))}
          </div>
        )}
      </div>
    )
  }

  return (
    <Link
      href={item.href ?? '#'}
      className={cn(
        'flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors',
        'hover:bg-accent hover:text-accent-foreground',
        isActive
          ? 'bg-primary text-primary-foreground hover:bg-primary/90 hover:text-primary-foreground'
          : 'text-muted-foreground',
        depth > 0 && 'pl-6',
        collapsed && 'justify-center px-2'
      )}
    >
      {item.icon && (
        <item.icon className={cn('h-4 w-4 shrink-0', collapsed && 'mx-auto')} />
      )}
      {!collapsed && <span className="flex-1">{item.title}</span>}
      {!collapsed && item.badge !== undefined && (
        <span className="ml-auto flex h-5 w-5 items-center justify-center rounded-full bg-primary/10 text-xs text-primary">
          {item.badge}
        </span>
      )}
    </Link>
  )
}

export function Sidebar({ items, collapsed, className }: SidebarProps) {
  return (
    <div
      className={cn(
        'flex flex-col',
        collapsed ? 'w-16' : 'w-64',
        'transition-all duration-300',
        className
      )}
    >
      <ScrollArea className="flex-1 px-2 py-2">
        <nav className="space-y-1">
          {items.map((item) => (
            <NavItemComponent key={item.title} item={item} collapsed={collapsed} />
          ))}
        </nav>
      </ScrollArea>
    </div>
  )
}
