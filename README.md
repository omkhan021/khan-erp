# Khan Trader's ERP

> A full-featured, production-ready Enterprise Resource Planning system built for trading companies.
> **Stack:** Java 21 + Spring Boot 3 · Oracle 19 · Next.js 14 · Docker

---

## Table of Contents

1. [Overview](#overview)
2. [Modules](#modules)
3. [Technology Stack](#technology-stack)
4. [Architecture](#architecture)
5. [Project Structure](#project-structure)
6. [Prerequisites](#prerequisites)
7. [Quick Start (Development)](#quick-start-development)
8. [Docker Deployment](#docker-deployment)
9. [Production Deployment](#production-deployment)
10. [Database Setup](#database-setup)
11. [API Reference](#api-reference)
12. [Authentication & Authorization](#authentication--authorization)
13. [GL Posting Integration](#gl-posting-integration)
14. [Financial Reports](#financial-reports)
15. [Configuration Reference](#configuration-reference)
16. [Development Guide](#development-guide)
17. [Testing](#testing)
18. [CI/CD](#cicd)
19. [Troubleshooting](#troubleshooting)
20. [Roadmap](#roadmap)

---

## Overview

Khan Trader's ERP is a web-based, multi-module enterprise accounting and operations system. It covers the complete financial lifecycle of a trading company — from procurement and inventory through to sales, accounts payable/receivable, general ledger reporting, HR and payroll, and manufacturing.

Key design principles:
- **Double-entry accounting enforced at all times** — no module can bypass the GL posting engine
- **Modular monolith** — single deployable JAR, but cleanly separated Maven modules that can be extracted into microservices later
- **Audit trail on everything** — every record tracks `createdAt`, `updatedAt`, `createdBy`, `updatedBy`, and all state transitions are logged
- **Soft deletes** — financial records are never hard-deleted; they are deactivated/cancelled and retained for history
- **Optimistic locking** — every entity has a `@Version` field to prevent lost updates under concurrent access
- **Multi-currency** — all transaction amounts stored in both transaction currency and base currency (PKR default)

---

## Modules

| # | Module | Phase | Status | Description |
|---|---|---|---|---|
| 1 | **General Ledger** | 1 | ✅ Complete | Chart of accounts, journal entry, posting engine, trial balance, P&L, balance sheet, cash flows, budgeting |
| 2 | **Accounts Payable** | 1 | ✅ Complete | Supplier management, invoices, payments, cheque printing, post-dated cheques, aging, tax registers |
| 3 | **Accounts Receivable** | 1 | ✅ Complete | Customer management, invoicing, receipts, dunning letters, cash projection, aging, sales tax returns |
| 4 | **Fixed Assets** | 2 | 🔜 Planned | Asset register, depreciation (SL/DB/Hours), WIP, revaluation, bar-coded asset tags |
| 5 | **Materials Management** | 2 | 🔜 Planned | Inventory (raw/packing/finished/spares), GRN, GDN, relocations, physical inventory, barcode |
| 6 | **Procurement** | 2 | 🔜 Planned | Requisitions → RFQ → supplier quotes → PO → GRN → AP invoice matching |
| 7 | **Sales** | 3 | 🔜 Planned | Quotations → orders → GDN → invoicing, credit check, commissions, territory analysis |
| 8 | **Manufacturing** | 3 | 🔜 Planned | BOM, manufacturing orders, routing, production scheduling, wastage analysis |
| 9 | **HR + Payroll** | 4 | 🔜 Planned | Employees, payroll, leave, attendance, gratuity, provident fund |
| 10 | **Training** | 4 | 🔜 Planned | Programs, courses, admissions, instructor utilization |

---

## Technology Stack

### Backend
| Component | Technology | Version |
|---|---|---|
| Language | Java | 21 (LTS) |
| Framework | Spring Boot | 3.2.3 |
| Build | Maven (multi-module) | 3.9.6 |
| ORM | Spring Data JPA + Hibernate | 6.x |
| Database | Oracle | 19c |
| JDBC Driver | ojdbc11 | 23.3.0 |
| Migrations | Flyway | 10.x |
| Auth | Spring Security 6 + JWT (jjwt) | 0.12.5 |
| Mapping | MapStruct | 1.5.5 |
| Reports | JasperReports | 6.21.0 |
| Cache | Caffeine (Spring Cache) | — |
| API Docs | SpringDoc OpenAPI 3 | 2.x |
| Logging | SLF4J + Logback | — |
| Validation | Jakarta Bean Validation | 3.x |

### Frontend
| Component | Technology | Version |
|---|---|---|
| Framework | Next.js (App Router) | 14.2 |
| Language | TypeScript | 5.4 |
| Styling | Tailwind CSS + shadcn/ui | 3.4 |
| Data Fetching | TanStack Query | v5 |
| Client State | Zustand | 4.5 |
| Forms | React Hook Form + Zod | 7.x / 3.x |
| Tables | TanStack Table | v8 |
| Charts | Recharts | 2.x |
| Icons | Lucide React | — |
| HTTP | Axios | 1.7 |

### Infrastructure
| Component | Technology |
|---|---|
| Container | Docker + Docker Compose |
| Reverse Proxy | Nginx (TLS 1.2/1.3, rate limiting, gzip) |
| CI | GitHub Actions |
| Oracle Container | gvenzl/oracle-xe:21-slim-faststart |

---

## Architecture

```
┌────────────────────────────────────────────────────────────────┐
│                         CLIENT (Browser)                        │
│  Next.js 14 · TypeScript · Tailwind · shadcn/ui · TanStack Q  │
└───────────────────────────┬────────────────────────────────────┘
                            │  HTTPS · REST/JSON · JWT Bearer
                            │  (Nginx reverse proxy)
┌───────────────────────────▼────────────────────────────────────┐
│                    SPRING BOOT API (Tomcat)                     │
│                                                                  │
│  erp-auth ──► Spring Security ──► JWT Filter                   │
│                                                                  │
│  erp-gl  ◄──────────────────────────────────────────────────┐  │
│  (GlPostingServiceImpl)                                      │  │
│         ▲          ▲          ▲          ▲                   │  │
│      erp-ap     erp-ar     erp-fa     erp-hr                 │  │
│   (Payables) (Receivables)(Assets)  (Payroll)                │  │
│                                                              │  │
│  erp-core: BaseEntity, GlPostingService interface ──────────┘  │
│  erp-reports: JasperReports PDF/Excel generation               │
└───────────────────────────┬────────────────────────────────────┘
                            │  JDBC (HikariCP pool, max 20)
┌───────────────────────────▼────────────────────────────────────┐
│                       Oracle 19c (schema: ERP)                  │
│  Flyway migrations V1–V5 (core → auth → GL → AP → AR)         │
│  39-account Chart of Accounts seeded for trading company        │
└────────────────────────────────────────────────────────────────┘
```

### Module Dependency Graph

```
erp-api  ──depends on──►  erp-gl, erp-ap, erp-ar, erp-auth, erp-reports, ...
erp-gl   ──depends on──►  erp-core
erp-ap   ──depends on──►  erp-core, erp-gl
erp-ar   ──depends on──►  erp-core, erp-gl
erp-auth ──depends on──►  erp-core
erp-*    ──depends on──►  erp-core  (all modules)
```

> **Key rule:** No module imports from another business module except via the `erp-core` interfaces. `erp-ap` and `erp-ar` call `GlPostingService` (defined in `erp-core`, implemented in `erp-gl`) — they never directly access GL tables.

---

## Project Structure

```
erp/
├── backend/                              # Java/Maven backend
│   ├── pom.xml                           # Parent POM (com.khantrader:erp-parent:1.0.0)
│   │
│   ├── erp-core/                         # Shared foundation
│   │   └── src/main/java/com/khantrader/erp/core/
│   │       ├── entity/                   # BaseEntity, Company, FiscalYear, FiscalPeriod, Currency, ExchangeRate
│   │       ├── dto/                      # ApiResponse<T>, PageResponse<T>, ErrorDetail, GlPostingRequest
│   │       ├── service/                  # GlPostingService (interface)
│   │       ├── exception/               # ErpException, EntityNotFoundException, ErrorCode, GlobalExceptionHandler
│   │       ├── config/                   # AuditConfig (@EnableJpaAuditing), JpaConfig
│   │       └── util/                     # NumberSequenceGenerator, AmountUtils
│   │
│   ├── erp-auth/                         # Security & identity
│   │   └── src/main/java/com/khantrader/erp/auth/
│   │       ├── entity/                   # UserEntity, RoleEntity, PermissionEntity
│   │       ├── repository/              # UserRepository, RoleRepository, PermissionRepository
│   │       ├── service/                  # AuthService, JwtService, UserDetailsServiceImpl
│   │       ├── filter/                   # JwtAuthenticationFilter
│   │       ├── config/                   # SecurityConfig (CORS, CSRF, session, BCrypt)
│   │       ├── controller/              # AuthController (/api/v1/auth/**)
│   │       └── dto/                      # LoginRequest/Response, UserDto, CreateUserRequest
│   │
│   ├── erp-gl/                           # General Ledger (53 files)
│   │   └── src/main/java/com/khantrader/erp/gl/
│   │       ├── entity/                   # GlAccountEntity, GlJournalEntity, GlJournalLineEntity,
│   │       │                             # GlBudgetEntity, GlAccountBalanceEntity, GlRecurringJournalEntity
│   │       ├── repository/              # All GL repositories with JPQL queries
│   │       ├── service/                  # GlJournalService, GlAccountService, GlPostingServiceImpl,
│   │       │                             # GlAccountBalanceService, GlReportService, FiscalPeriodService
│   │       ├── controller/              # GlAccountController, GlJournalController, GlReportController,
│   │       │                             # GlBudgetController, FiscalPeriodController
│   │       ├── dto/                      # All GL DTOs (records)
│   │       ├── mapper/                   # GlAccountMapper, GlJournalMapper (MapStruct)
│   │       ├── exception/               # GlExceptionHandler, domain exceptions
│   │       └── test/                     # GlJournalServiceTest (JUnit 5 + Mockito)
│   │
│   ├── erp-ap/                           # Accounts Payable
│   │   └── src/main/java/com/khantrader/erp/ap/
│   │       ├── entity/                   # SupplierEntity, ApInvoiceEntity, ApPaymentEntity, ApPdcEntity, ...
│   │       ├── repository/              # All AP repositories
│   │       ├── service/                  # SupplierService, ApInvoiceService, ApPaymentService,
│   │       │                             # ApCreditNoteService, ApPdcService, ApReportService
│   │       ├── controller/              # SupplierController, ApInvoiceController, ApPaymentController,
│   │       │                             # ApCreditNoteController, ApPdcController, ApReportController
│   │       ├── dto/                      # All AP DTOs
│   │       └── mapper/                   # SupplierMapper, ApInvoiceMapper, ApPaymentMapper
│   │
│   ├── erp-ar/                           # Accounts Receivable
│   │   └── src/main/java/com/khantrader/erp/ar/
│   │       ├── entity/                   # CustomerEntity, ArInvoiceEntity, ArReceiptEntity, ArPdcEntity,
│   │       │                             # ArDunningLetterEntity, ...
│   │       ├── repository/              # All AR repositories
│   │       ├── service/                  # CustomerService, ArInvoiceService, ArReceiptService,
│   │       │                             # ArCreditNoteService, ArPdcService, DunningService, ArReportService
│   │       ├── controller/              # CustomerController, ArInvoiceController, ArReceiptController,
│   │       │                             # ArCreditNoteController, ArPdcController, DunningController, ArReportController
│   │       ├── dto/                      # All AR DTOs
│   │       └── mapper/                   # CustomerMapper, ArInvoiceMapper, ArReceiptMapper
│   │
│   ├── erp-fa/                           # Fixed Assets (stub, Phase 2)
│   ├── erp-mm/                           # Materials Management (stub, Phase 2)
│   ├── erp-procurement/                  # Procurement (stub, Phase 2)
│   ├── erp-sales/                        # Sales (stub, Phase 3)
│   ├── erp-manufacturing/                # Manufacturing (stub, Phase 3)
│   ├── erp-hr/                           # HR + Payroll (stub, Phase 4)
│   ├── erp-training/                     # Training (stub, Phase 4)
│   │
│   ├── erp-reports/                      # Shared JasperReports service
│   │   └── src/main/java/com/khantrader/erp/reports/
│   │       └── service/ReportService.java  # generateReport(name, params, format) → byte[]
│   │
│   ├── erp-api/                          # Spring Boot entry point
│   │   ├── src/main/java/com/khantrader/erp/ErpApplication.java
│   │   ├── src/main/java/com/khantrader/erp/config/OpenApiConfig.java
│   │   └── src/main/resources/
│   │       ├── application.yml           # All configuration
│   │       ├── application-prod.yml      # Production overrides
│   │       └── db/migration/             # Flyway SQL scripts
│   │           ├── V1__core_tables.sql   # COMPANIES, CURRENCIES, FISCAL_YEARS/PERIODS, AUDIT_LOG
│   │           ├── V2__auth_tables.sql   # ERP_USERS, ROLES, PERMISSIONS + 66 permissions seeded
│   │           ├── V3__gl_tables.sql     # GL_ACCOUNTS + 39-account COA, GL_JOURNALS, GL_BUDGETS, ...
│   │           ├── V4__ap_tables.sql     # AP_SUPPLIERS, AP_INVOICES, AP_PAYMENTS, AP_PDC, ...
│   │           └── V5__ar_tables.sql     # AR_CUSTOMERS, AR_INVOICES, AR_RECEIPTS, AR_DUNNING_LETTERS, ...
│   │
│   ├── Dockerfile                        # Multi-stage Java 21 build
│   └── mvnw / .mvn/                      # Maven wrapper (3.9.6)
│
├── frontend/                             # Next.js 14 frontend
│   ├── src/
│   │   ├── app/
│   │   │   ├── (auth)/login/             # Login page
│   │   │   └── (app)/
│   │   │       ├── layout.tsx            # App shell (sidebar + header) with auth guard
│   │   │       ├── dashboard/            # KPI cards + charts
│   │   │       ├── gl/                   # GL pages (accounts, journals, reports, budgets)
│   │   │       ├── ap/                   # AP pages (suppliers, invoices, payments, aging)
│   │   │       └── ar/                   # AR pages (customers, invoices, receipts, aging, statements)
│   │   ├── components/
│   │   │   ├── ui/                       # 22 shadcn/ui components
│   │   │   └── shared/                   # DataTable, PageHeader, StatCard, StatusBadge, etc.
│   │   ├── hooks/                        # TanStack Query hooks per module
│   │   ├── stores/                       # Zustand: auth.store, ui.store
│   │   ├── lib/                          # api.ts (Axios + JWT refresh), utils, constants
│   │   ├── types/                        # TypeScript types per module
│   │   └── providers/                    # QueryProvider, ThemeProvider
│   ├── Dockerfile                        # Multi-stage Node 20 build (standalone output)
│   └── package.json
│
├── db/
│   └── init/01_create_user.sql           # Oracle schema/user creation (run once as SYSDBA)
│
├── nginx/
│   └── nginx.conf                        # Reverse proxy, TLS, rate limiting, gzip, security headers
│
├── docker-compose.yml                    # Full stack: Oracle + backend + frontend + Nginx
├── .env.example                          # All environment variables with descriptions
├── .gitignore
└── .github/
    └── workflows/ci.yml                  # GitHub Actions: build + test + lint
```

---

## Prerequisites

| Tool | Minimum Version | Notes |
|---|---|---|
| Java JDK | 21 | [Eclipse Temurin](https://adoptium.net) recommended |
| Maven | 3.9+ | Or use included `./mvnw` wrapper |
| Node.js | 20 LTS | Required for frontend |
| npm | 10+ | Comes with Node 20 |
| Docker Desktop | 4.x | For containerised Oracle |
| Oracle 19c | 19.x | Or use Docker image (see below) |

---

## Quick Start (Development)

### Step 1 — Clone and configure environment

```bash
git clone <repo-url> erp
cd erp
cp .env.example .env
# Edit .env — set JWT_SECRET to a random 64-char string at minimum
```

### Step 2 — Start Oracle database

```bash
# Pulls ~2GB gvenzl/oracle-xe:21-slim-faststart image on first run
docker compose up oracle-db -d

# Monitor startup (takes 60–120 seconds first time)
docker logs -f erp-oracle
# Wait until you see: "DATABASE IS READY TO USE!"
```

### Step 3 — Create Oracle schema (first time only)

```bash
docker exec -i erp-oracle sqlplus sys/"$(grep ORACLE_SYS_PASSWORD .env | cut -d= -f2)"@XEPDB1 as sysdba \
  < db/init/01_create_user.sql
```

This creates:
- `erp_user` — application runtime user (CRUD access)
- `ERP` — schema owner (holds all tables)
- `erp_readonly` — read-only reporting user

### Step 4 — Build and run the backend

```bash
cd backend

# First build (downloads dependencies ~200MB)
./mvnw clean install -DskipTests

# Run with dev profile
./mvnw spring-boot:run -pl erp-api \
  -Dspring-boot.run.jvmArguments="-Dspring.profiles.active=default"
```

Flyway runs automatically on startup and applies all migrations (V1–V5).

**Verify backend is up:**
```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}

# Swagger UI:
open http://localhost:8080/swagger-ui.html
```

### Step 5 — Run the frontend

```bash
cd frontend
npm install
npm run dev
```

**Open the app:** http://localhost:3000

**Default login:**
| Field | Value |
|---|---|
| Username | `admin` |
| Password | `Admin@1234` |

---

## Docker Deployment

### Start everything with Docker Compose

```bash
# Build images and start all services
docker compose up --build -d

# Check status
docker compose ps

# View logs
docker compose logs -f erp-backend
docker compose logs -f erp-frontend
```

**Service endpoints:**
| Service | URL |
|---|---|
| App (via Nginx) | http://localhost |
| Backend direct | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |
| Oracle SQL*Plus | `docker exec -it erp-oracle sqlplus erp_user@XEPDB1` |

### Stop and clean up

```bash
# Stop (preserve data)
docker compose down

# Stop and remove volumes (⚠️ destroys database data)
docker compose down -v
```

---

## Production Deployment

### 1. SSL certificates

Place your certificate files in `nginx/ssl/`:
```
nginx/ssl/
├── cert.pem
└── key.pem
```

Or use Let's Encrypt with Certbot. Update `nginx/nginx.conf` with your domain name.

### 2. Environment configuration

```bash
cp .env.example .env.prod

# Critical production settings:
JWT_SECRET=<random 64+ character string — use: openssl rand -base64 64>
DB_PASSWORD=<strong password>
ORACLE_SYS_PASSWORD=<strong password>
SPRING_PROFILE=prod
```

### 3. Deploy

```bash
docker compose --env-file .env.prod up --build -d
```

### 4. Production checklist

- [ ] JWT_SECRET is a cryptographically random string (min 64 chars)
- [ ] Oracle passwords are strong and not default
- [ ] SSL certificates installed in `nginx/ssl/`
- [ ] `SPRING_PROFILE=prod` (stricter logging, larger connection pool)
- [ ] Change `admin` user password immediately after first login
- [ ] Oracle `open_cursors` set to 1000+ (done by `01_create_user.sql`)
- [ ] Backup strategy for Oracle data volume

---

## Database Setup

### Schema overview

All tables live in the `ERP` Oracle schema. Flyway manages versioned migrations:

| Migration | Tables | Seed data |
|---|---|---|
| V1 — Core | COMPANIES, CURRENCIES, EXCHANGE_RATES, FISCAL_YEARS, FISCAL_PERIODS, AUDIT_LOG, NUMBER_SEQUENCES | 8 currencies (PKR, USD, EUR, GBP, AED, SAR, CNY, JPY), Khan Traders company, FY2024-25 with 14 periods |
| V2 — Auth | ERP_USERS, ROLES, PERMISSIONS, ROLE_PERMISSIONS, USER_ROLES, REFRESH_TOKENS | 13 roles, 66 permissions, admin user (password: Admin@1234) |
| V3 — GL | GL_ACCOUNTS, GL_JOURNALS, GL_JOURNAL_LINES, GL_BUDGETS, GL_ACCOUNT_BALANCES, GL_RECURRING_JOURNALS | 39-account Chart of Accounts for trading company |
| V4 — AP | AP_SUPPLIERS, AP_INVOICES, AP_INVOICE_LINES, AP_PAYMENTS, AP_PAYMENT_ALLOCATIONS, AP_PREPAYMENTS, AP_CREDIT_NOTES, AP_PDC | — |
| V5 — AR | AR_CUSTOMERS, AR_INVOICES, AR_INVOICE_LINES, AR_RECEIPTS, AR_RECEIPT_ALLOCATIONS, AR_PREPAYMENTS, AR_CREDIT_NOTES, AR_PDC, AR_DUNNING_LETTERS | — |

### Seeded Chart of Accounts

```
1000  Current Assets (header)
  1010  Cash in Hand
  1020  Bank Accounts (header)
    1021  Main Bank Account - HBL
    1022  Secondary Bank - MCB
  1030  Accounts Receivable Control
  1040  Inventory
  1050  Prepaid Expenses
1100  Fixed Assets (header)
  1110  Property Plant & Equipment
  1120  Accumulated Depreciation
2000  Current Liabilities (header)
  2010  Accounts Payable Control
  2020  Accrued Expenses
  2030  Sales Tax Payable
  2040  Income Tax Payable
  2050  Short Term Loans
2100  Long Term Liabilities (header)
  2110  Long Term Loans
3000  Owner's Equity (header)
  3010  Capital
  3020  Retained Earnings
  3030  Current Year Profit/Loss
4000  Revenue (header)
  4010  Sales Revenue
  4020  Sales Returns
  4030  Other Income
5000  Cost of Goods Sold (header)
  5010  Purchases
  5020  Purchase Returns
  5030  Freight In
6000  Operating Expenses (header)
  6010  Salaries & Wages
  6020  Rent Expense
  6030  Utilities
  6040  Depreciation Expense
  6050  Marketing & Advertising
  6060  Office Supplies
  6070  Travel & Entertainment
  6080  Bank Charges
  6090  Miscellaneous Expenses
7000  Tax Expense (header)
  7010  Income Tax Expense
```

---

## API Reference

All endpoints require `Authorization: Bearer <jwt-token>` except `/api/v1/auth/**`.

Full interactive documentation: **http://localhost:8080/swagger-ui.html**

### Auth

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/auth/login` | Login → returns JWT + refresh token |
| POST | `/api/v1/auth/refresh` | Exchange refresh token for new JWT |
| POST | `/api/v1/auth/logout` | Invalidate current token |
| GET | `/api/v1/auth/me` | Current user profile + permissions |
| POST | `/api/v1/auth/change-password` | Change own password |
| POST | `/api/v1/auth/users` | Create user (admin only) |

**Login example:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@1234"}'
```

### General Ledger

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/gl/accounts` | List accounts (paginated, ?companyId=) |
| POST | `/api/v1/gl/accounts` | Create GL account |
| GET | `/api/v1/gl/accounts/tree` | Hierarchical account tree |
| GET | `/api/v1/gl/accounts/{id}/balance` | Account balance for a period |
| GET | `/api/v1/gl/journals` | List journals (?status=&type=&from=&to=) |
| POST | `/api/v1/gl/journals` | Create journal (status: DRAFT) |
| POST | `/api/v1/gl/journals/{id}/submit` | DRAFT → SUBMITTED |
| POST | `/api/v1/gl/journals/{id}/approve` | SUBMITTED → APPROVED |
| POST | `/api/v1/gl/journals/{id}/post` | APPROVED → POSTED (updates balances) |
| POST | `/api/v1/gl/journals/{id}/reverse` | Creates reversing journal |
| POST | `/api/v1/gl/journals/{id}/void` | Voids a posted journal |
| GET | `/api/v1/gl/reports/trial-balance` | Trial balance (?periodId=&comparative=) |
| GET | `/api/v1/gl/reports/profit-loss` | P&L statement (?periodId=&ytd=) |
| GET | `/api/v1/gl/reports/balance-sheet` | Balance sheet (?periodId=) |
| GET | `/api/v1/gl/reports/cash-flows` | Cash flow statement |
| GET | `/api/v1/gl/reports/budget-variance` | Budget vs actual variance |

### Accounts Payable

| Method | Endpoint | Description |
|---|---|---|
| GET/POST | `/api/v1/ap/suppliers` | List / create suppliers |
| GET/{id} | `/api/v1/ap/suppliers/{id}/ledger` | Supplier account ledger |
| GET | `/api/v1/ap/invoices` | List AP invoices (?status=&supplierId=) |
| POST | `/api/v1/ap/invoices` | Create AP invoice |
| POST | `/api/v1/ap/invoices/{id}/post` | Post invoice (auto-creates GL journal) |
| POST | `/api/v1/ap/payments` | Create supplier payment |
| POST | `/api/v1/ap/payments/{id}/post` | Post payment + allocate to invoices |
| GET | `/api/v1/ap/reports/aging` | AP aging report (0-30/31-60/61-90/91-120/120+) |
| GET | `/api/v1/ap/reports/input-tax-register` | Input tax register |
| GET | `/api/v1/ap/pdc` | Post-dated cheques list |
| POST | `/api/v1/ap/pdc/{id}/clear` | Clear PDC → creates payment |

### Accounts Receivable

| Method | Endpoint | Description |
|---|---|---|
| GET/POST | `/api/v1/ar/customers` | List / create customers |
| GET | `/api/v1/ar/customers/{id}/statement` | Customer account statement |
| GET | `/api/v1/ar/invoices` | List AR invoices |
| POST | `/api/v1/ar/invoices/{id}/post` | Post invoice (auto-creates GL journal) |
| POST | `/api/v1/ar/receipts` | Create customer receipt |
| POST | `/api/v1/ar/receipts/{id}/post` | Post receipt + allocate to invoices |
| POST | `/api/v1/ar/dunning/generate` | Generate dunning letters for overdue customers |
| GET | `/api/v1/ar/reports/aging` | AR aging report |
| GET | `/api/v1/ar/reports/cash-projection` | Expected receipts projection |
| GET | `/api/v1/ar/reports/output-tax-register` | Output tax register |

> All report endpoints support `?format=json` (default), `?format=pdf`, or `?format=excel`

---

## Authentication & Authorization

### JWT Flow

```
1. POST /api/v1/auth/login  →  { token (24h), refreshToken (7d), user, permissions }
2. Include header:  Authorization: Bearer <token>
3. On 401:  POST /api/v1/auth/refresh  →  new { token, refreshToken }
4. POST /api/v1/auth/logout  →  token blacklisted in Caffeine cache
```

### Roles

| Role | Access |
|---|---|
| `ROLE_ADMIN` | All modules, all operations |
| `ROLE_GL_USER` | General Ledger full access |
| `ROLE_AP_USER` | Accounts Payable |
| `ROLE_AR_USER` | Accounts Receivable |
| `ROLE_FA_USER` | Fixed Assets |
| `ROLE_MM_USER` | Materials Management |
| `ROLE_PROCUREMENT_USER` | Procurement |
| `ROLE_SALES_USER` | Sales |
| `ROLE_MFG_USER` | Manufacturing |
| `ROLE_HR_USER` | HR + Payroll |
| `ROLE_TRAINING_USER` | Training |
| `ROLE_REPORT_VIEWER` | Read-only reports across all modules |

### Permissions (sample)

Each role has granular permissions. Examples:

```
GL_ACCOUNT_VIEW, GL_ACCOUNT_CREATE, GL_ACCOUNT_EDIT
GL_JOURNAL_CREATE, GL_JOURNAL_SUBMIT, GL_JOURNAL_APPROVE, GL_JOURNAL_POST, GL_JOURNAL_REVERSE
GL_BUDGET_VIEW, GL_BUDGET_EDIT
AP_SUPPLIER_VIEW, AP_SUPPLIER_CREATE, AP_INVOICE_CREATE, AP_INVOICE_APPROVE, AP_PAYMENT_POST
AR_CUSTOMER_VIEW, AR_INVOICE_CREATE, AR_RECEIPT_POST, AR_DUNNING_GENERATE
```

66 permissions total across all modules.

---

## GL Posting Integration

All modules that create financial transactions use the `GlPostingService` interface (defined in `erp-core`, implemented in `erp-gl`). This is the **only** way to write to the GL — no module writes directly to `GL_JOURNALS` or `GL_JOURNAL_LINES`.

### How it works

```java
// In ApInvoiceService.postInvoice():
GlPostingRequest request = new GlPostingRequest(
    companyId,
    invoice.getFiscalPeriod().getFiscalPeriodId(),
    "AP",                       // sourceModule
    "VENDOR_INVOICE",           // sourceDocumentType
    invoice.getInvoiceId(),     // sourceDocumentId — enables drill-down
    "Supplier Invoice: " + invoice.getInvoiceNumber(),
    invoice.getCurrencyCode(),
    invoice.getExchangeRate(),
    invoice.getInvoiceDate(),
    List.of(
        // Debit each expense line
        new GlPostingLine(line.getGlAccount().getId(), lineTotal, ZERO, line.getDescription(), ...),
        // Credit AP control account
        new GlPostingLine(supplier.getApControlAccount().getId(), ZERO, netAmount, "AP Control", ...)
    )
);

Long journalId = glPostingService.postToGl(request);
```

### Auto-post flow

When called from AP/AR/FA/HR, `GlPostingServiceImpl.postToGl()` automatically:
1. Creates journal in DRAFT status
2. Submits it
3. Approves it
4. Posts it (updates account balances)

This means source-module postings are immediate and fully posted — unlike user-entered manual journals which go through the approval workflow.

### Drill-down

Because every system journal stores `source_module` + `source_document_id`, you can always drill from a GL journal back to the originating document:

```
GET /api/v1/gl/journals?sourceModule=AP&sourceDocumentId=1234
→ Returns the GL journal created when AP invoice #1234 was posted
```

---

## Financial Reports

All financial reports are available as JSON (default), PDF, or Excel via the `?format=` query parameter.

| Report | Endpoint | Description |
|---|---|---|
| Trial Balance | `GET /api/v1/gl/reports/trial-balance` | All accounts with opening, period, and closing balances |
| Profit & Loss | `GET /api/v1/gl/reports/profit-loss` | Revenue and expense summary, gross/net profit |
| Balance Sheet | `GET /api/v1/gl/reports/balance-sheet` | Assets, liabilities, and equity at a point in time |
| Cash Flows | `GET /api/v1/gl/reports/cash-flows` | Operating, investing, financing activities |
| Budget Variance | `GET /api/v1/gl/reports/budget-variance` | Actual vs budget with variance % |
| AP Aging | `GET /api/v1/ap/reports/aging` | Outstanding payables by age bucket |
| AP Input Tax | `GET /api/v1/ap/reports/input-tax-register` | Input sales tax register |
| Purchase Register | `GET /api/v1/ap/reports/purchase-register` | All posted purchase invoices |
| AR Aging | `GET /api/v1/ar/reports/aging` | Outstanding receivables by age bucket |
| AR Output Tax | `GET /api/v1/ar/reports/output-tax-register` | Output sales tax register |
| Customer Statement | `GET /api/v1/ar/reports/customer-statement` | Full account statement for a customer |
| Cash Projection | `GET /api/v1/ar/reports/cash-projection` | Expected receipts from invoices + PDC |

---

## Configuration Reference

All configuration is in `backend/erp-api/src/main/resources/application.yml`.
Override with environment variables.

| Environment Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:oracle:thin:@localhost:1521/XEPDB1` | Oracle JDBC URL |
| `DB_USERNAME` | `erp_user` | Database username |
| `DB_PASSWORD` | `erp_password` | Database password (**change in production**) |
| `DB_SCHEMA` | `ERP` | Oracle schema name |
| `JWT_SECRET` | *(insecure default)* | JWT signing key — **must change in production** (min 64 chars) |
| `JWT_EXPIRATION` | `86400` | Access token expiry in seconds (24 hours) |
| `JWT_REFRESH_EXPIRATION` | `604800` | Refresh token expiry in seconds (7 days) |
| `SERVER_PORT` | `8080` | Backend server port |
| `CORS_ORIGINS` | `http://localhost:3000` | Comma-separated allowed frontend origins |
| `SPRING_PROFILE` | `default` | Spring profile (`default` or `prod`) |
| `NEXT_PUBLIC_API_URL` | `http://localhost:8080` | Frontend → backend API base URL |
| `ORACLE_SYS_PASSWORD` | `Oracle1234` | Oracle SYS password for Docker (**change in production**) |

---

## Development Guide

### Adding a new business module (e.g., Fixed Assets)

1. **Create the Maven module** — copy `erp-fa/pom.xml` pattern, add dependency on `erp-core` (and `erp-gl` if posting to GL)

2. **Add entities** — extend `BaseEntity`, use `@Table(schema="ERP")`, use Oracle sequences for IDs

3. **Create a Flyway migration** — add `V6__fa_tables.sql` in `erp-api/src/main/resources/db/migration/`

4. **Add the module to `erp-api/pom.xml`** dependencies

5. **Register in `ErpApplication`** — `@SpringBootApplication(scanBasePackages = "com.khantrader.erp")` already picks up new packages

6. **Post to GL** — inject `GlPostingService` from `erp-core`, build a `GlPostingRequest`, call `postToGl()`

7. **Generate document numbers** — inject `NumberSequenceGenerator`, call `nextNumber(companyId, "FA", "ASSET", year)`

8. **Serve reports** — inject `ReportService` from `erp-reports`, place `.jasper` files in `src/main/resources/reports/`

### Working with financial amounts

```java
// ✅ Always use BigDecimal
BigDecimal amount = new BigDecimal("1234.56");

// ✅ Use AmountUtils for rounding
BigDecimal rounded = AmountUtils.round(amount, currency.getDecimalPlaces());

// ✅ Use AmountUtils for FX conversion
BigDecimal baseAmount = AmountUtils.convert(amount, exchangeRate);

// ❌ Never use double/float for money
double wrong = 1234.56; // floating point errors!
```

### Journal entry lifecycle

```
DRAFT → SUBMITTED → APPROVED → POSTED
                              → REVERSED (creates new POSTED reversal journal)
                  → CANCELLED (only from DRAFT/SUBMITTED)
              POSTED → VOID   (admin only, balance reversal applied)
```

---

## Testing

### Backend unit tests

```bash
cd backend
./mvnw test
```

Tests use JUnit 5 + Mockito. The `GlJournalServiceTest` covers:
- Post valid balanced journal → success
- Post unbalanced journal → throws `JournalNotBalancedException`
- Post to closed fiscal period → throws `FiscalPeriodClosedException`
- Reverse posted journal → creates balancing reversal
- Attempt to post already-posted journal → throws `InvalidJournalStatusException`

### Frontend type checking + lint

```bash
cd frontend
npm run type-check   # tsc --noEmit
npm run lint         # ESLint
npm test             # Vitest
```

### Manual smoke test

1. Login as `admin` / `Admin@1234`
2. GL → Chart of Accounts → verify 39 accounts loaded
3. GL → Journals → New Journal → enter balanced entry → Post
4. GL → Reports → Trial Balance → verify balances updated
5. AP → Suppliers → New Supplier → create
6. AP → Invoices → New Invoice → add lines → Post → verify GL journal created
7. GL → Journals → verify auto-posted AP journal with drill-back link

---

## CI/CD

### GitHub Actions workflows (`.github/workflows/ci.yml`)

**Triggers:** Push or PR to `main` or `develop`

**Jobs:**
1. `backend-build` — Java 21, Maven cache, `mvn verify` (compile + test + package), JaCoCo coverage, Checkstyle, artifact upload
2. `frontend-build` — Node 20, pnpm 9, lint + type-check + test + build, artifact upload
3. `docker-build-validate` — builds Docker images (push to `main`/`develop` only)
4. `ci-status` — required status gate (blocks merge if any job fails)

Uses `concurrency` groups to cancel in-progress runs on the same branch.

---

## Troubleshooting

### Oracle won't start

```bash
# Check Oracle container health
docker inspect --format='{{.State.Health.Status}}' erp-oracle

# View Oracle startup logs
docker logs erp-oracle 2>&1 | tail -50

# Oracle needs ~2GB RAM — ensure Docker Desktop has at least 4GB assigned
```

### Flyway migration fails

```bash
# Check migration status
curl http://localhost:8080/actuator/flyway

# If you need to repair a failed migration
docker exec -it erp-oracle sqlplus erp_user/erp_password@XEPDB1
SQL> DELETE FROM ERP.flyway_schema_history WHERE success = 0;
SQL> COMMIT;
```

### JWT token issues

```bash
# Verify JWT secret length (must be base64-decodable and ≥ 512 bits for HS512)
echo -n "$JWT_SECRET" | wc -c   # Should be >= 88 chars for base64-encoded 512-bit key
# Or use a simpler strong string: openssl rand -base64 64
```

### Backend fails to connect to Oracle

```bash
# Test connectivity
docker exec erp-backend curl -s telnet://oracle-db:1521 2>&1 | head -1

# Verify Oracle service name
docker exec erp-oracle lsnrctl status
# Look for service "XEPDB1"
```

### `ORA-01000: maximum open cursors exceeded`

The `db/init/01_create_user.sql` sets `open_cursors=1000`. If you're still hitting this:
```sql
ALTER SYSTEM SET OPEN_CURSORS=2000 SCOPE=BOTH;
```

---

## Roadmap

### Phase 2 — Supply Chain (Months 5–7)
- [ ] **Fixed Assets** — asset register, depreciation (straight-line, diminishing balance, hours/production), WIP capitalization, revaluation, bar-coded asset tags, disposal
- [ ] **Materials Management** — multi-warehouse inventory, GRN/GDN/MRN, physical inventory worksheet, FIFO/AVCO/Standard costing, barcodes
- [ ] **Procurement** — purchase requisitions → RFQ → supplier quote comparison → PO → GRN → AP invoice matching, change orders, quality checklist

### Phase 3 — Revenue & Operations (Months 8–10)
- [ ] **Sales** — quotations → orders → delivery (GDN) → AR invoicing, credit limit enforcement, commission management, backorder handling, territory analysis, salesperson performance
- [ ] **Manufacturing** — BOM, manufacturing orders, work centres, routing, job reports, production planning/scheduling, downtime analysis, inside/outside processing, wastage analysis

### Phase 4 — People & Training (Months 11–13)
- [ ] **HR + Payroll** — employee database (regular/contractual/daily wages/internship), salary structures, payroll runs, pay slips, bank transfer letters, leave management, attendance (time recording integration), overtime, gratuity, provident fund, income tax, final settlement
- [ ] **Training** — programs, courses, classes, fee structures, admissions, instructor utilization analysis, defaulters listing

### Phase 5 — Advanced Features (Months 14–15)
- [ ] MRP (Material Requirements Planning)
- [ ] Email integration (dunning letters, pay slips, PO confirmations via SMTP)
- [ ] Dashboard KPI customization per role
- [ ] Advanced financial consolidation (multi-company)
- [ ] Mobile-responsive optimizations
- [ ] Oracle performance tuning (query plans, index optimization)
- [ ] Full end-to-end Playwright test suite

---

## License

Proprietary — Khan Traders. All rights reserved.

---

*Built with Spring Boot 3 · Oracle 19 · Next.js 14*
