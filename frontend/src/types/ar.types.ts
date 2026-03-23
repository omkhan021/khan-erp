import type { Currency, FiscalPeriod, InvoiceStatus, PaymentStatus } from './common.types'
import type { GlAccount } from './gl.types'

export interface Customer {
  id: number
  code: string
  name: string
  legalName: string
  taxId: string
  email: string
  phone: string
  address: string
  city: string
  country: string
  currency: Currency
  paymentTerms: number
  creditLimit: number
  currentBalance: number
  glAccount: GlAccount | null
  isActive: boolean
  contactPerson: string
  notes: string
  createdAt: string
  updatedAt: string
}

export interface CreateCustomerRequest {
  code: string
  name: string
  legalName?: string
  taxId?: string
  email?: string
  phone?: string
  address?: string
  city?: string
  country?: string
  currencyId: number
  paymentTerms?: number
  creditLimit?: number
  glAccountId?: number | null
  isActive?: boolean
  contactPerson?: string
  notes?: string
}

export interface ArInvoiceLine {
  id?: number
  description: string
  quantity: number
  unitPrice: number
  discount: number
  taxRate: number
  taxAmount: number
  lineTotal: number
  glAccount: GlAccount | null
  glAccountId: number | null
  lineOrder: number
}

export interface ArInvoice {
  id: number
  invoiceNumber: string
  customer: Customer
  customerId: number
  date: string
  dueDate: string
  currency: Currency
  exchangeRate: number
  period: FiscalPeriod
  status: InvoiceStatus
  subtotal: number
  taxAmount: number
  total: number
  amountReceived: number
  amountDue: number
  lines: ArInvoiceLine[]
  description: string
  reference: string
  createdBy: string
  approvedBy: string | null
  postedBy: string | null
  createdAt: string
  updatedAt: string
  postedAt: string | null
  daysOverdue: number
}

export interface CreateArInvoiceRequest {
  customerId: number
  date: string
  dueDate: string
  currencyId: number
  exchangeRate: number
  periodId: number
  description?: string
  reference?: string
  lines: Array<{
    description: string
    quantity: number
    unitPrice: number
    discount?: number
    taxRate?: number
    glAccountId: number
    lineOrder: number
  }>
}

export interface ArReceiptLine {
  invoice: ArInvoice
  invoiceId: number
  amountApplied: number
  discount: number
}

export interface ArReceipt {
  id: number
  receiptNumber: string
  customer: Customer
  customerId: number
  date: string
  currency: Currency
  exchangeRate: number
  period: FiscalPeriod
  status: PaymentStatus
  totalAmount: number
  reference: string
  description: string
  bankAccount: GlAccount | null
  lines: ArReceiptLine[]
  createdBy: string
  postedBy: string | null
  createdAt: string
  updatedAt: string
  postedAt: string | null
}

export interface CreateArReceiptRequest {
  customerId: number
  date: string
  currencyId: number
  exchangeRate: number
  periodId: number
  reference?: string
  description?: string
  bankAccountId: number
  lines: Array<{
    invoiceId: number
    amountApplied: number
    discount?: number
  }>
}

export interface CustomerStatement {
  customer: Customer
  fromDate: string
  toDate: string
  openingBalance: number
  transactions: Array<{
    date: string
    type: string
    reference: string
    description: string
    debit: number
    credit: number
    balance: number
  }>
  closingBalance: number
}

export interface ArAgingBucket {
  customerId: number
  customerCode: string
  customerName: string
  current: number
  days1to30: number
  days31to60: number
  days61to90: number
  days91to120: number
  over120: number
  total: number
}

export interface ArAgingReport {
  asOfDate: string
  buckets: ArAgingBucket[]
  totals: {
    current: number
    days1to30: number
    days31to60: number
    days61to90: number
    days91to120: number
    over120: number
    total: number
  }
}
