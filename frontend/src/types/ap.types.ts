import type { Currency, FiscalPeriod, InvoiceStatus, PaymentStatus } from './common.types'
import type { GlAccount } from './gl.types'

export interface Supplier {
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
  bankName: string
  bankAccount: string
  notes: string
  createdAt: string
  updatedAt: string
}

export interface CreateSupplierRequest {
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
  bankName?: string
  bankAccount?: string
  notes?: string
}

export interface ApInvoiceLine {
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

export interface ApInvoice {
  id: number
  invoiceNumber: string
  supplierInvoiceNumber: string
  supplier: Supplier
  supplierId: number
  date: string
  dueDate: string
  currency: Currency
  exchangeRate: number
  period: FiscalPeriod
  status: InvoiceStatus
  subtotal: number
  taxAmount: number
  total: number
  amountPaid: number
  amountDue: number
  lines: ApInvoiceLine[]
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

export interface CreateApInvoiceRequest {
  supplierInvoiceNumber?: string
  supplierId: number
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

export interface ApPaymentLine {
  invoice: ApInvoice
  invoiceId: number
  amountApplied: number
  discount: number
}

export interface ApPayment {
  id: number
  paymentNumber: string
  supplier: Supplier
  supplierId: number
  date: string
  currency: Currency
  exchangeRate: number
  period: FiscalPeriod
  status: PaymentStatus
  totalAmount: number
  reference: string
  description: string
  bankAccount: GlAccount | null
  lines: ApPaymentLine[]
  createdBy: string
  postedBy: string | null
  createdAt: string
  updatedAt: string
  postedAt: string | null
}

export interface CreateApPaymentRequest {
  supplierId: number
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

export interface AgingBucket {
  supplierId: number
  supplierCode: string
  supplierName: string
  current: number
  days1to30: number
  days31to60: number
  days61to90: number
  days91to120: number
  over120: number
  total: number
}

export interface AgingReport {
  asOfDate: string
  buckets: AgingBucket[]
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
