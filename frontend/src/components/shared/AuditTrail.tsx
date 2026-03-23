import * as React from 'react'
import { formatDateTime } from '@/lib/utils'
import { cn } from '@/lib/utils'
import type { AuditEntry } from '@/types/common.types'

interface AuditTrailProps {
  entries: AuditEntry[]
  className?: string
}

const ACTION_STYLES: Record<string, string> = {
  CREATE: 'bg-green-500',
  UPDATE: 'bg-blue-500',
  DELETE: 'bg-red-500',
  APPROVE: 'bg-yellow-500',
  POST: 'bg-indigo-500',
  VOID: 'bg-gray-500',
  REVERSE: 'bg-purple-500',
  SUBMIT: 'bg-cyan-500',
}

export function AuditTrail({ entries, className }: AuditTrailProps) {
  if (!entries || entries.length === 0) {
    return (
      <p className="text-sm text-muted-foreground py-4 text-center">
        No audit trail entries.
      </p>
    )
  }

  return (
    <div className={cn('relative', className)}>
      <div className="absolute left-4 top-0 bottom-0 w-px bg-border" />
      <div className="space-y-4">
        {entries.map((entry) => (
          <div key={entry.id} className="relative flex gap-4 pl-10">
            <div
              className={cn(
                'absolute left-2.5 flex h-3 w-3 items-center justify-center rounded-full',
                ACTION_STYLES[entry.action] ?? 'bg-gray-400'
              )}
            />
            <div className="flex-1 rounded-md border bg-card p-3 shadow-sm">
              <div className="flex items-center justify-between gap-2 mb-1">
                <span className="text-sm font-medium">{entry.action}</span>
                <span className="text-xs text-muted-foreground">
                  {formatDateTime(entry.timestamp)}
                </span>
              </div>
              <p className="text-xs text-muted-foreground">
                By <span className="font-medium text-foreground">{entry.user}</span>
              </p>
              {entry.note && (
                <p className="mt-1 text-xs text-muted-foreground">{entry.note}</p>
              )}
              {entry.changes && Object.keys(entry.changes).length > 0 && (
                <div className="mt-2 space-y-1">
                  {Object.entries(entry.changes).map(([field, change]) => (
                    <div key={field} className="flex gap-2 text-xs">
                      <span className="text-muted-foreground min-w-[80px] font-mono">{field}:</span>
                      <span className="text-red-500 line-through">
                        {JSON.stringify(change.old)}
                      </span>
                      <span className="text-muted-foreground">→</span>
                      <span className="text-green-600">
                        {JSON.stringify(change.new)}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
