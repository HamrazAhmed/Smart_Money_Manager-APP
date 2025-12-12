# Architecture Specification — Smart Money Manager

This document details the software architecture, fixed-point financial calculation models, deterministic PDF rendering engine, and local-first data design powering the **Smart Money Manager** Android application.

---

## 1. Architectural Philosophy

The application is built on three foundational tenets:

1. **Dual Financial Domain Model:** Unifies personal household budgeting (income/expense tracking, category limits, recurring subscriptions) with professional B2B client invoicing (customer directory, line-item taxes/discounts, invoice lifecycles).
2. **Fixed-Point Financial Accuracy:** Financial arithmetic never uses IEEE-754 floating-point types (`Float` or `Double`) due to rounding inaccuracies. All calculations are executed using an immutable fixed-point `Money` data structure backed by integer cents.
3. **Deterministic On-Device Output:** Professional PDF invoices are compiled entirely on-device using Android's native `PdfDocument` canvas engine. Zero external cloud rendering servers, zero privacy exposure, and 100% offline functionality.

---

## 2. Layered System Architecture

```mermaid
flowchart TD
    subgraph Presentation["Presentation Layer (Jetpack Compose + Material 3)"]
        HOME[HomeScreen\nMonthly Cashflow & Health Dashboard]
        BUDGET[BudgetScreens\nCategory Budget Limits & Progress Bars]
        TRANS[TransactionsScreen\nIncome/Expense Logger with Receipt Photos]
        INV[InvoiceScreens\nInvoice Editor, Line Items & Status Tracking]
        CUST[CustomerScreens\nClient Directory & Business Profile]
        VM[MainViewModel\nStateFlows & Coroutines]
    end

    subgraph DomainCalculation["Domain & Calculation Engines"]
        MONEY[Money.kt\nFixed-Point Arithmetic Engine]
        INVCALC[InvoiceCalculator\nTaxes, Line Items, Discounts & Balance Due]
        REC[RecurrenceEngine\nScheduled Transactions Scheduler]
        AI[SmartAiAssist\nCategory Heuristics & Multi-Tone Payment Reminders]
    end

    subgraph PDFEngine["Document Generation & Sharing"]
        PDF[InvoicePdfEngine\nNative A4 Canvas Drawing: android.graphics.pdf.PdfDocument]
        PROV[Android FileProvider\nSecure Sandboxed PDF Intent Sharing]
    end

    subgraph PersistenceSecurity["Persistence & Security Layer"]
        ROOM[(Encrypted Room Database\nsmart_money_db)]
        SEC[SecurityManagers\nKeyStore AES-256-GCM PIN Guard]
        EXPORT[BackupAndExportManager\nCSV Exporter & Google Drive AppData Sync]
    end

    HOME --> VM
    BUDGET --> VM
    TRANS --> VM
    INV --> VM
    CUST --> VM
    VM --> MONEY
    VM --> INVCALC
    VM --> REC
    VM --> AI
    VM --> PDF
    PDF --> PROV
    VM --> ROOM
    VM --> EXPORT
    SEC --> ROOM
```

---

## 3. Financial Calculation Models

### 3.1 Fixed-Point Currency (`Money.kt`)
Represents amounts as a 64-bit signed integer count of smallest currency units (e.g., USD cents):
$$\text{amountCents} = \text{round}(\text{decimalValue} \times 100)$$

* Addition, subtraction, multiplication, and proportional allocations guarantee zero fractional loss.
* Formats currency strings dynamically matching user locale (USD `$`, EUR `€`, GBP `£`, PKR `₨`, INR `₹`, etc.).

### 3.2 Invoice Arithmetic Model (`InvoiceCalculator`)
For an invoice with $N$ line items:

$$\text{LineGross}_i = \text{Quantity}_i \times \text{UnitPrice}_i$$
$$\text{LineDiscount}_i = \begin{cases} \text{FixedDiscount}_i & \text{if fixed} \\ \text{LineGross}_i \times \frac{\text{DiscountPercent}_i}{100} & \text{if percent} \end{cases}$$
$$\text{LineNet}_i = \text{LineGross}_i - \text{LineDiscount}_i$$
$$\text{LineTax}_i = \text{LineNet}_i \times \frac{\text{TaxRatePercent}_i}{100}$$

Summary rollups:
$$\text{Subtotal} = \sum_{i=1}^N \text{LineNet}_i, \quad \text{TotalTax} = \sum_{i=1}^N \text{LineTax}_i$$
$$\text{InvoiceTotal} = \text{Subtotal} + \text{TotalTax} + \text{ShippingFee} - \text{GlobalDiscount}$$
$$\text{BalanceDue} = \text{InvoiceTotal} - \text{AmountPaid}$$

---

## 4. Invoice Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Create New Invoice
    DRAFT --> SENT : Send / Share PDF to Client
    SENT --> PARTIALLY_PAID : Partial Payment Received
    PARTIALLY_PAID --> PAID : Full Balance Settled
    SENT --> PAID : Full Balance Settled
    SENT --> OVERDUE : Due Date Passed & Balance > 0
    PARTIALLY_PAID --> OVERDUE : Due Date Passed
    OVERDUE --> PAID : Late Payment Settled
    DRAFT --> CANCELLED : Invoice Voided
    SENT --> CANCELLED : Invoice Voided
    PAID --> [*]
    CANCELLED --> [*]
```

---

## 5. Native Deterministic PDF Engine (`InvoicePdfEngine`)

Instead of rendering via fragile HTML-to-PDF WebViews, `InvoicePdfEngine` draws directly onto a native Android `PdfDocument` vector canvas using precise millimeter-to-point coordinate geometry:

* **Page Geometry:** Standard ISO A4 portrait ($595 \times 842$ pt at 72 DPI).
* **Header Block:** Renders business profile logo, legal company title, tax registration ID, and invoice identification badge (`#INV-2026-001`).
* **Client & Dates Block:** Two-column billing grid displaying customer name, billing address, issue date, payment terms, and due date.
* **Line Items Table:** Formatted table with auto-wrapping text, quantity, unit rate, tax breakdown, and right-aligned line totals.
* **Totals & Payment Summary:** Right-aligned totals box displaying Subtotal, Discounts, Applied Taxes, Total Amount, Amount Paid, and **Balance Due**.
* **Payment Instructions & Notes:** Embedded bank details, wire instructions, IBAN, and custom thank-you notes.

---

## 6. Offline Smart AI Assistant (`SmartAiAssist`)

Operates 100% on-device with zero cloud latency:

1. **Transaction Category Mapper:** Analyzes transaction description tokens against keyword dictionaries (e.g. `"Starbucks"` $\to$ `"Food"`, `"Uber"` $\to$ `"Transport"`, `"AWS"` $\to$ `"Subscriptions"`).
2. **Multi-Tone Payment Reminder Engine:** Automatically formats ready-to-send payment reminder text for overdue invoices:
   * **Professional:** Formal legal phrasing for corporate accounts.
   * **Friendly:** Warm and polite reminder for regular clients.
   * **Short:** Direct SMS-friendly notification.
3. **Line-Item Auto-Descriptor:** Auto-expands short service titles (e.g. `"Web"` $\to$ `"Website Design & Development: Responsive multi-page UI styling and deployment"`).

---

## 7. Database Schema (`AppDatabase`)

```mermaid
erDiagram
    customers ||--o{ invoices : "billed_to"
    invoices ||--o{ invoice_items : "contains"
    categories ||--o{ transactions : "classifies"
    categories ||--o{ budgets : "limits"

    customers {
        string id PK
        string name
        string email
        string phone
        string address
        string notes
        long createdAt
    }

    invoices {
        string id PK
        string invoiceNumber
        string customerId FK
        string status
        long issueDate
        long dueDate
        long subtotalCents
        long taxCents
        long totalCents
        long paidCents
        string notes
    }

    invoice_items {
        string id PK
        string invoiceId FK
        string title
        string description
        int quantity
        long rateCents
        float taxRate
        long totalCents
    }

    transactions {
        string id PK
        string type
        long amountCents
        string categoryId FK
        string description
        long date
        boolean isRecurring
        string receiptPhotoUri
    }

    budgets {
        string id PK
        string categoryId FK
        long limitCents
        string period
    }
```

---

## 8. Security & Data Protection

* **SQLCipher Encryption:** The local Room SQLite database is encrypted at rest.
* **KeyStore PIN Lock:** User authentication PIN is hashed with cryptographic salt using the hardware **Android KeyStore**.
* **Scoped Backup:** Cloud sync is isolated to the user's personal Google Drive `appDataFolder`.
