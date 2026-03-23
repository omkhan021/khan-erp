import type { FiscalPeriod, Currency, CostCenter, Department, JournalStatus } from './common.types'

export type AccountType = 'ASSET' | 'LIABILITY' | 'EQUITY' | 'REVENUE' | 'EXPENSE'
export type NormalBalance = 'DEBIT' | 'CREDIT'
export type JournalType = 'GENERAL' | 'SALES' | 'PURCHASE' | 'CASH' | 'BANK' | 'ADJUSTMENT' | 'OPENING' | 'CLOSING'

export interface GlAccount {
  id: number
  code: string
  name: string
  fullName: string
  accountType: AccountType
  normalBalance: NormalBalance
  level: number
  parent: GlAccount | null
  parentId: number | null
  children?: GlAccount[]
  isActive: boolean
  isControlAccount: boolean
  allowDirectPosting: boolean
  currency: Currency | null
  description: string
  openingBalance: number
  currentBalance: number
  createdAt: string
  updatedAt: string
}

export interface CreateGlAccountRequest {
  code: string
  name: string
  accountType: AccountType
  normalBalance: NormalBalance
  parentId?: number | null
  isActive?: boolean
  isControlAccount?: boolean
  allowDirectPosting?: boolean
  currencyId?: number | null
  description?: string
  openingBalance?: number
}

export interface UpdateGlAccountRequest extends Partial<CreateGlAccountRequest> {}

export interface GlJournalLine {
  id?: number
  account: GlAccount | null
  accountId: number | null
  description: string
  debit: number
  credit: number
  costCenter: CostCenter | null
  costCenterId: number | null
  department: Department | null
  departmentId: number | null
  lineOrder: number
}

export interface GlJournal {
  id: number
  journalNumber: string
  date: string
  type: JournalType
  description: string
  reference: string
  currency: Currency
  exchangeRate: number
  period: FiscalPeriod
  status: JournalStatus
  totalDebit: number
  totalCredit: number
  lines: GlJournalLine[]
  createdBy: string
  approvedBy: string | null
  postedBy: string | null
  reversalOf: number | null
  reversedBy: number | null
  createdAt: string
  updatedAt: string
  postedAt: string | null
  approvedAt: string | null
}

export interface CreateGlJournalRequest {
  date: string
  type: JournalType
  description: string
  reference?: string
  currencyId: number
  exchangeRate: number
  periodId: number
  lines: Array<{
    accountId: number
    description: string
    debit: number
    credit: number
    costCenterId?: number | null
    departmentId?: number | null
  }>
}

export interface TrialBalanceRow {
  accountId: number
  accountCode: string
  accountName: string
  accountType: AccountType
  level: number
  openingDebit: number
  openingCredit: number
  periodDebit: number
  periodCredit: number
  closingDebit: number
  closingCredit: number
}

export interface TrialBalanceReport {
  period: FiscalPeriod
  comparativePeriod: FiscalPeriod | null
  rows: TrialBalanceRow[]
  totals: {
    openingDebit: number
    openingCredit: number
    periodDebit: number
    periodCredit: number
    closingDebit: number
    closingCredit: number
  }
  generatedAt: string
}

export interface ProfitLossSection {
  name: string
  accounts: Array<{
    accountId: number
    accountCode: string
    accountName: string
    amount: number
    comparativeAmount: number | null
  }>
  total: number
  comparativeTotal: number | null
}

export interface ProfitLossReport {
  period: FiscalPeriod
  comparativePeriod: FiscalPeriod | null
  revenue: ProfitLossSection[]
  expenses: ProfitLossSection[]
  totalRevenue: number
  totalExpenses: number
  netProfit: number
  comparativeTotalRevenue: number | null
  comparativeTotalExpenses: number | null
  comparativeNetProfit: number | null
  generatedAt: string
}

export interface BalanceSheetSection {
  name: string
  accounts: Array<{
    accountId: number
    accountCode: string
    accountName: string
    amount: number
  }>
  total: number
}

export interface BalanceSheetReport {
  asOfDate: string
  assets: BalanceSheetSection[]
  liabilities: BalanceSheetSection[]
  equity: BalanceSheetSection[]
  totalAssets: number
  totalLiabilities: number
  totalEquity: number
  generatedAt: string
}

export interface Budget {
  id: number
  name: string
  fiscalYear: FiscalPeriod
  account: GlAccount
  periods: Array<{
    period: FiscalPeriod
    budgetAmount: number
    actualAmount: number
    variance: number
    variancePercent: number
  }>
  totalBudget: number
  totalActual: number
  totalVariance: number
}
