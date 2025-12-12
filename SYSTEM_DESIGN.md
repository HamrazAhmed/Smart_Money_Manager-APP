# System Design — Smart Money Manager

**Smart Money Manager** is a local-first Android personal finance and B2B client invoicing platform built with **Kotlin, Jetpack Compose, fixed-point `BigDecimal`/`Long` arithmetic (`Money`), Android `PdfDocument` vector rendering, Room SQLite, and PBKDF2 + AES-256-GCM encrypted Google Drive cloud backup**.

---

## 1. System Goals & Design Principles

1. **Zero Floating-Point Monetary Drift:** Monetary values are never stored or computed as `Float` or `Double`. All currency values use 64-bit integer minor units (`minorUnits: Long`, cents/paisa) in `Money.kt` paired with `BigDecimal` scaling.
2. **Unified Personal + Freelance Ledger:** Combines daily income/expense tracking, budgets, savings goals, and recurring rules with full client management and invoicing (`CustomerEntity`, `InvoiceEntity`, `InvoiceItemEntity`, `InvoicePaymentEntity`).
3. **Deterministic On-Device Document Generation:** Invoices render directly onto `android.graphics.pdf.PdfDocument` vector canvases without HTML/WebView rendering or cloud PDF APIs.
4. **Hardened Data Portability & Security:** Supports RFC 4180 CSV export with spreadsheet formula-injection neutralization, structured JSON export, `.smmbak` encrypted local backups, and Google Drive REST v3 sync.

---

## 2. High-Level Component Architecture

```mermaid
flowchart TD
    subgraph UI["Presentation Layer (Jetpack Compose + Material 3)"]
        HOME["HomeScreen (Cashflow & Overview)"]
        TX["AddTransactionScreen & TransactionsHistoryScreen"]
        BUD["BudgetScreens (Budgets, SavingsGoals, Insights)"]
        INV["InvoiceScreens & CustomerAndProfileScreens"]
        SET["SettingsScreens & MonthlyReportScreen"]
        VM["MainViewModel (StateFlows + UDF)"]
    end

    subgraph Domain["Domain & Rendering Engines"]
        MON["Money.kt (Fixed-Point Minor Units + BigDecimal)"]
        ICALC["InvoiceCalculator (Line Items, Taxes, Discounts)"]
        REC["RecurrenceEngine (Scheduled Transactions)"]
        AI["SmartAiAssist (Category Mapper + Multi-Tone Reminders)"]
        PDF["InvoicePdfEngine (A4 Native PdfDocument Vector Engine)"]
    end

    subgraph Persistence["Persistence, Security & Backup"]
        DB[("AppDatabase (Room SQLite, 14 Entities, 9 DAOs)")]
        PREF["AppPreferences (DataStore)"]
        SEC["SecurityManagers (AppLock + PinManager)"]
        BKP["BackupAndExportManager (CSV, JSON, .smmbak AES-256-GCM)"]
        DRV["GoogleDriveSyncManager (OkHttp REST v3)"]
    end

    UI --> VM --> Domain & DB & PREF & SEC & BKP
    PDF --> FileProvider["Android FileProvider (Sandboxed Sharing)"]
    BKP --> DRV --> DriveAPI["Google Drive REST v3"]
```

---

## 3. Core Subsystems & Domain Design

### 3.1 Fixed-Point Financial Engine (`Money.kt` & `InvoiceCalculator.kt`)
- **`Money(minorUnits: Long, currency: String)`:** Queries `java.util.Currency.getInstance(currency).defaultFractionDigits` dynamically.
- **Precision Scaling:** `timesQuantityMilli(quantityMilli)` scales thousandths via `BigDecimal.HALF_UP`; `percent(bps)` uses integer basis points (`100 bps = 1.00%`) so tax and discount math never suffers binary rounding drift.

### 3.2 Native A4 PDF Pipeline (`InvoicePdfEngine.kt`)
- Draws business headers, invoice metadata, two-column customer billing blocks, auto-wrapped line-item tables, tax/discount summaries, and payment instructions directly onto native Android `PdfDocument` A4 pages (`595 x 842` pt).
- Shares output safely via `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`) with temporary read-only URI permissions.

### 3.3 Room Relational Schema (`AppDatabase.kt`)
Houses 14 Room entities across 9 DAOs (`TransactionDao`, `CategoryDao`, `BudgetDao`, `SavingsGoalDao`, `CustomerDao`, `InvoiceDao`, `BusinessProfileDao`, `InvoiceSettingsDao`, `RecurringDao`), indexed on `(userId, dateEpochDay)`, `(userId, categoryId, dateEpochDay)`, and unique `(recurringRuleId, occurrenceDateEpochDay)` to prevent duplicate scheduled transaction generation.

---

## 4. Security, Export Hardening & Google Drive Sync

### 4.1 CSV Formula Injection Mitigation (`BackupAndExportManager.kt`)
`exportTransactionsToCsv()` prepends UTF-8 BOM (`\uFEFF`) for Excel compatibility and neutralizes spreadsheet formula injection by prefixing any cell beginning with `=`, `+`, `-`, or `@` with a single quote (`'`), plus RFC 4180 quote escaping.

### 4.2 Encrypted `.smmbak` Container & Google Drive Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as SettingsScreens / MainActivity
    participant BKP as BackupAndExportManager
    participant DRV as GoogleDriveSyncManager
    participant API as Google Drive v3 API

    User->>UI: Enters Passphrase (+ Optional OAuth Token)
    UI->>BKP: pushToGoogleDrive(context, userId, passphrase, token)
    BKP->>BKP: exportAllDataToJson() -> JSON bytes
    BKP->>BKP: PBKDF2WithHmacSHA256 (600k iters, 16B salt) + AES-256-GCM (12B IV)
    BKP->>BKP: Prepend magic "SMMB" + salt + IV + ciphertext -> Base64
    BKP->>DRV: uploadToGoogleDrive(base64, token)
    DRV->>DRV: Cache locally (filesDir/SmartMoney_Encrypted_Backup.pvault)
    alt OAuth Token Provided
        DRV->>API: POST multipart / PATCH media (SmartMoney_Encrypted_Backup.pvault)
    end
    DRV-->>UI: Sync result / file ID
```

### 4.3 Manifest & Lock Hardening
- `android:allowBackup="false"` blocks unauthenticated ADB data extraction.
- Supports PIN + Biometric gating (`AppLockManager`, `PinManager`) with `androidx.biometric`.

---

## 5. Architectural Trade-Offs

- **Local Room SQLite + Application-Level Encryption:** Financial records stay locally isolated inside Android's sandboxed Room database (`AppDatabase`) with encrypted `.smmbak` / Drive exports rather than requiring third-party cloud bookkeeping servers.
- **Offline Caching Before Network Upload:** `GoogleDriveSyncManager` always saves an encrypted snapshot locally in `context.filesDir` before attempting Drive REST v3 sync, ensuring durability even in offline environments.
