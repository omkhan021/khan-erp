'use client'

import * as React from 'react'
import { Check, ChevronsUpDown, Search } from 'lucide-react'
import { cn } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { Input } from '@/components/ui/input'
import { ScrollArea } from '@/components/ui/scroll-area'
import { useAccounts } from '@/hooks/gl/useGlAccounts'
import type { AccountType } from '@/types/gl.types'

interface AccountPickerProps {
  value?: number | null
  onChange?: (value: number | null) => void
  placeholder?: string
  disabled?: boolean
  className?: string
  accountType?: AccountType
  allowDirectPostingOnly?: boolean
}

export function AccountPicker({
  value,
  onChange,
  placeholder = 'Select account...',
  disabled,
  className,
  accountType,
  allowDirectPostingOnly = true,
}: AccountPickerProps) {
  const [open, setOpen] = React.useState(false)
  const [search, setSearch] = React.useState('')

  const { data } = useAccounts({
    search,
    accountType,
    isActive: true,
    pageSize: 50,
  })

  const accounts = Array.isArray(data) ? data : (data as unknown as { data: unknown[] })?.data ?? []

  const selectedAccount = React.useMemo(
    () => accounts.find((a: Record<string, unknown>) => a.id === value),
    [accounts, value]
  ) as { id: number; code: string; name: string } | undefined

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          className={cn('w-full justify-between font-normal', className)}
          disabled={disabled}
        >
          {selectedAccount
            ? `${selectedAccount.code} – ${selectedAccount.name}`
            : placeholder}
          <ChevronsUpDown className="ml-2 h-4 w-4 shrink-0 opacity-50" />
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-[400px] p-0" align="start">
        <div className="flex items-center border-b px-3 py-2">
          <Search className="h-4 w-4 mr-2 text-muted-foreground" />
          <Input
            placeholder="Search by code or name..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="border-0 p-0 focus-visible:ring-0 text-sm"
          />
        </div>
        <ScrollArea className="max-h-64">
          {accounts.length === 0 ? (
            <div className="py-6 text-center text-sm text-muted-foreground">
              No accounts found.
            </div>
          ) : (
            <div className="p-1">
              {accounts.map((account: Record<string, unknown>) => (
                <button
                  key={account.id as number}
                  className={cn(
                    'flex w-full items-center gap-2 rounded-sm px-2 py-1.5 text-sm hover:bg-accent',
                    value === account.id && 'bg-accent'
                  )}
                  onClick={() => {
                    onChange?.(value === account.id ? null : (account.id as number))
                    setOpen(false)
                    setSearch('')
                  }}
                >
                  <Check
                    className={cn(
                      'h-4 w-4 shrink-0',
                      value === account.id ? 'opacity-100' : 'opacity-0'
                    )}
                  />
                  <span className="font-mono text-xs text-muted-foreground w-20 shrink-0">
                    {account.code as string}
                  </span>
                  <span className="flex-1 text-left truncate">{account.name as string}</span>
                </button>
              ))}
            </div>
          )}
        </ScrollArea>
      </PopoverContent>
    </Popover>
  )
}
