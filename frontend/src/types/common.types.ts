export type JournalStatus = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'POSTED' | 'CANCELLED' | 'REVERSED'
export type InvoiceStatus = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'POSTED' | 'PAID' | 'CANCELLED' | 'PARTIALLY_PAID'
export type PaymentStatus = 'DRAFT' | 'POSTED' | 'CANCELLED'

export interface FiscalYear {
  id: number
  name: string
  startDate: string
  endDate: string
  isClosed: boolean
  isCurrent: boolean
}

export interface FiscalPeriod {
  id: number
  fiscalYear: FiscalYear
  name: string
  periodNumber: number
  startDate: string
  endDate: string
  isClosed: boolean
  isCurrent: boolean
}

export interface Currency {
  id: number
  code: string
  name: string
  symbol: string
  decimalPlaces: number
  isBase: boolean
  isActive: boolean
}

export interface Company {
  id: number
  name: string
  legalName: string
  taxId: string
  address: string
  phone: string
  email: string
  website: string
  baseCurrency: Currency
  logo: string | null
  financialYearStart: number
}

export interface CostCenter {
  id: number
  code: string
  name: string
  isActive: boolean
}

export interface Department {
  id: number
  code: string
  name: string
  isActive: boolean
}

export interface AuditEntry {
  id: number
  action: string
  user: string
  timestamp: string
  changes: Record<string, { old: unknown; new: unknown }>
  note?: string
}

export type SortOrder = 'asc' | 'desc'

export interface TableState {
  page: number
  pageSize: number
  sortBy: string
  sortOrder: SortOrder
  search: string
}
