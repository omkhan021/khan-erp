export const API_ROUTES = {
  // Auth
  AUTH_LOGIN: '/auth/login/',
  AUTH_REFRESH: '/auth/refresh/',
  AUTH_LOGOUT: '/auth/logout/',
  AUTH_ME: '/auth/me/',

  // GL
  GL_ACCOUNTS: '/gl/accounts/',
  GL_ACCOUNT: (id: number) => `/gl/accounts/${id}/`,
  GL_JOURNALS: '/gl/journals/',
  GL_JOURNAL: (id: number) => `/gl/journals/${id}/`,
  GL_JOURNAL_POST: (id: number) => `/gl/journals/${id}/post/`,
  GL_JOURNAL_APPROVE: (id: number) => `/gl/journals/${id}/approve/`,
  GL_JOURNAL_REVERSE: (id: number) => `/gl/journals/${id}/reverse/`,
  GL_JOURNAL_VOID: (id: number) => `/gl/journals/${id}/void/`,
  GL_TRIAL_BALANCE: '/gl/reports/trial-balance/',
  GL_PROFIT_LOSS: '/gl/reports/profit-loss/',
  GL_BALANCE_SHEET: '/gl/reports/balance-sheet/',
  GL_BUDGETS: '/gl/budgets/',

  // AP
  AP_SUPPLIERS: '/ap/suppliers/',
  AP_SUPPLIER: (id: number) => `/ap/suppliers/${id}/`,
  AP_INVOICES: '/ap/invoices/',
  AP_INVOICE: (id: number) => `/ap/invoices/${id}/`,
  AP_INVOICE_APPROVE: (id: number) => `/ap/invoices/${id}/approve/`,
  AP_INVOICE_POST: (id: number) => `/ap/invoices/${id}/post/`,
  AP_PAYMENTS: '/ap/payments/',
  AP_PAYMENT: (id: number) => `/ap/payments/${id}/`,
  AP_AGING: '/ap/reports/aging/',

  // AR
  AR_CUSTOMERS: '/ar/customers/',
  AR_CUSTOMER: (id: number) => `/ar/customers/${id}/`,
  AR_INVOICES: '/ar/invoices/',
  AR_INVOICE: (id: number) => `/ar/invoices/${id}/`,
  AR_INVOICE_APPROVE: (id: number) => `/ar/invoices/${id}/approve/`,
  AR_INVOICE_POST: (id: number) => `/ar/invoices/${id}/post/`,
  AR_RECEIPTS: '/ar/receipts/',
  AR_RECEIPT: (id: number) => `/ar/receipts/${id}/`,
  AR_AGING: '/ar/reports/aging/',
  AR_STATEMENT: '/ar/reports/statement/',

  // Common
  FISCAL_PERIODS: '/common/fiscal-periods/',
  FISCAL_YEARS: '/common/fiscal-years/',
  CURRENCIES: '/common/currencies/',
  COST_CENTERS: '/common/cost-centers/',
  DEPARTMENTS: '/common/departments/',
  DASHBOARD: '/common/dashboard/',
} as const

export const PAGINATION_DEFAULTS = {
  PAGE: 1,
  PAGE_SIZE: 20,
  PAGE_SIZE_OPTIONS: [10, 20, 50, 100],
} as const

export const STATUS_COLORS = {
  DRAFT: 'bg-gray-100 text-gray-700 border-gray-200',
  SUBMITTED: 'bg-blue-100 text-blue-700 border-blue-200',
  APPROVED: 'bg-yellow-100 text-yellow-700 border-yellow-200',
  POSTED: 'bg-green-100 text-green-700 border-green-200',
  PAID: 'bg-green-100 text-green-700 border-green-200',
  CANCELLED: 'bg-red-100 text-red-700 border-red-200',
  REVERSED: 'bg-purple-100 text-purple-700 border-purple-200',
  PARTIALLY_PAID: 'bg-orange-100 text-orange-700 border-orange-200',
} as const

export const JOURNAL_TYPES = [
  { value: 'GENERAL', label: 'General' },
  { value: 'SALES', label: 'Sales' },
  { value: 'PURCHASE', label: 'Purchase' },
  { value: 'CASH', label: 'Cash' },
  { value: 'BANK', label: 'Bank' },
  { value: 'ADJUSTMENT', label: 'Adjustment' },
  { value: 'OPENING', label: 'Opening' },
  { value: 'CLOSING', label: 'Closing' },
] as const

export const ACCOUNT_TYPES = [
  { value: 'ASSET', label: 'Asset' },
  { value: 'LIABILITY', label: 'Liability' },
  { value: 'EQUITY', label: 'Equity' },
  { value: 'REVENUE', label: 'Revenue' },
  { value: 'EXPENSE', label: 'Expense' },
] as const

export const NORMAL_BALANCES = [
  { value: 'DEBIT', label: 'Debit' },
  { value: 'CREDIT', label: 'Credit' },
] as const

export const APP_NAME = 'Khan Trader ERP'
export const APP_VERSION = '1.0.0'
