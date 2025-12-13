# Smart Money Manager

> **An offline-first personal finance tracker and professional B2B invoice studio for Android.**  
> Track daily expenses, manage category budgets, and generate pixel-perfect A4 PDF invoices for clients—completely on-device with zero subscription fees and zero cloud lock-in.

[![Platform](https://img.shields.io/badge/Platform-Android_7.0+_(API_24+)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![PDF](https://img.shields.io/badge/PDF_Engine-Android_PdfDocument_(A4)-D32F2F?logo=adobeacrobatreader&logoColor=white)](https://developer.android.com/reference/android/graphics/pdf/PdfDocument)
[![Database](https://img.shields.io/badge/Database-Room_SQLite_(Encrypted)-003B57?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## Why Smart Money Manager?

Freelancers, contractors, and independent creators usually juggle two completely separate tools:
1. A personal budgeting app to track daily expenses and savings.
2. An expensive SaaS invoicing service (charging $15–$50/month) just to send a few client invoices.

**Smart Money Manager** unifies both domains into one private, local-first mobile command center:
* **Zero Monthly SaaS Subscriptions:** Generate unlimited professional client invoices directly from your phone.
* **Pixel-Accurate Native PDF Invoices:** Uses Android's native `PdfDocument` canvas engine—not slow or broken HTML converters.
* **Fixed-Point Financial Math:** Built with an integer-cents `Money` engine to eliminate floating-point calculation errors.
* **100% On-Device Privacy:** Your financial records and client details stay on your phone.

---

## Features at a Glance

### Personal Finance & Cashflow Dashboard
* **Net Cashflow Monitor:** Instant summary of total monthly income, expenses, and net savings.
* **Category Budgets:** Set spending limits for **Groceries**, **Housing**, **Transport**, **Dining**, **Utilities**, and **Entertainment** with color-coded warning thresholds.
* **Receipt Capture:** Attach photo receipts to any expense entry for tax and audit records.
* **Recurring Transactions:** Automate recurring monthly bills, subscriptions, or salaries.

### Professional Client Invoicing Studio
* **Customer Directory:** Save client contact information, company details, billing addresses, and payment notes.
* **Granular Line-Item Editor:** Add items with customizable quantities, unit rates, item-specific discounts, and line-level tax percentages.
* **Complete Lifecycle Tracking:** Track invoices across clear states:
  * **Draft:** Work in progress.
  * **Sent:** Dispatched to client.
  * **Partially Paid / Paid:** Track partial payments and remaining balance due.
  * **Overdue:** Highlights unpaid invoices past their due date.

### Deterministic On-Device PDF Generator
* Generates clean, professional **ISO A4 PDF invoices** rendered natively via Android's vector canvas.
* Includes business branding logo, tax registration numbers, payment terms, bank account / IBAN details, and custom notes.
* One-tap sharing via **WhatsApp**, **Email**, or **Google Drive** using secure Android `FileProvider` intents.

### On-Device Smart AI Assistant
* **Instant Category Auto-Suggest:** Keyword engine automatically maps transaction descriptions to categories (e.g., typing *"Uber"* suggests *Transport*, *"Starbucks"* suggests *Dining*).
* **Payment Reminder Generator:** One-click generation of ready-to-send payment reminder text formatted in **Professional**, **Friendly**, or **Short** tones.
* **Line-Item Auto-Descriptor:** Expands shorthand service notes into client-ready invoice descriptions.

### Hardware-Backed Security & Data Sovereignty
* **Sandboxed Local Database:** Your financial records live inside Android's private Room SQLite sandbox (`allowBackup="false"`).
* **Biometric & PIN Lock:** Protect sensitive financial data with biometric authentication and salted PIN protection.
* **Export & Encrypted Backup:** Export to formula-safe **CSV**, structured JSON, AES-256-GCM encrypted `.smmbak` vaults (600k PBKDF2 iterations), or Google Drive REST v3 sync.

---

## Directly Runnable Out of the Box?

> **YES! The app is 100% directly runnable out of the box.**

* **No server backend required:** Operates completely client-side using Android Room and SQLCipher.
* **No PDF cloud APIs needed:** Invoices are compiled in memory using the native Android graphics engine.
* **No mandatory API keys:** Category suggestions, payment reminders, and financial summaries operate 100% offline.

---

## What Do You Need to Supply? (BYOK)

| Component | Status | Notes |
|---|---|---|
| **Expense & Budget Engine** | **Included (Zero Setup)** | Runs on-device via Room SQLite. |
| **PDF Invoice Compiler** | **Included (Zero Setup)** | Generated natively via `PdfDocument`. |
| **Smart Category Mapper** | **Included (Zero Setup)** | 100% offline keyword heuristic engine. |
| **Multi-Tone Reminder Generator** | **Included (Zero Setup)** | Built-in offline copywriting engine. |
| **Google Gemini API Key** | **Optional** | For live conversational AI spending insights. Grab a free key from [Google AI Studio](https://aistudio.google.com/). |
| **Google Drive Cloud Backup** | **Optional** | Connect personal Google account for cloud backups. |

---

## Quickstart: Running the App Locally

### Prerequisites
* [Android Studio](https://developer.android.com/studio) (Koala, Ladybug, or newer).
* Android SDK (API 24 or newer).
* JDK 17 or JDK 21 (bundled with Android Studio).

### Step 1: Clone the Repository
```bash
git clone https://github.com/HamrazAhmed/Smart_Money_Manager-APP.git
cd Smart_Money_Manager-APP
```

### Step 2: Configure Environment Variables (Optional)
If you want to enable Google Gemini AI spending reflections:
1. Create a `.env` file in the project root:
   ```bash
   cp .env.example .env
   ```
2. Open `.env` and set your key:
   ```env
   GEMINI_API_KEY=AIzaSyYourActualKeyHere
   ```
*(If left blank, budgeting, invoicing, and PDF generation work 100% out of the box!)*

### Step 3: Open in Android Studio & Run
1. Open Android Studio, click **Open**, and select this folder.
2. Wait for Gradle sync to complete.
3. Select your device and press **Run** (`Shift + F10`).

### Step 4 (Alternative): Build APK from Terminal
```bash
# On Linux / macOS:
./gradlew assembleDebug

# On Windows (PowerShell):
.\gradlew.bat assembleDebug
```
The compiled debug APK will be generated at:  
`app/build/outputs/apk/debug/app-debug.apk`

---

## Architecture & Codebase

The project is structured according to **Clean Architecture**:

```
app/src/main/java/com/example/
├── MainActivity.kt               # Single Activity host with Edge-to-Edge display
├── data/
│   ├── backup/                   # BackupAndExportManager (CSV export, Drive sync)
│   ├── db/                       # Room Database, DAOs, Converters, Entities
│   └── prefs/                    # AppPreferences (currency symbol, tax rates)
├── domain/
│   ├── ai/                       # SmartAiAssist (offline category & reminder assistant)
│   ├── calc/                     # InvoiceCalculator & RecurrenceEngine
│   └── model/                    # Fixed-point Money class & immutable domain entities
├── pdf/
│   └── InvoicePdfEngine.kt       # Native vector canvas A4 PDF rendering engine
├── security/
│   └── SecurityManagers.kt       # KeyStore AES-256-GCM PIN lock
└── ui/
    ├── MainViewModel.kt          # Unified state holder and UI coroutine scope
    ├── components/               # Currency cards, status pills, budget progress bars
    ├── screens/
    │   ├── home/                 # HomeScreen (financial overview & quick actions)
    │   ├── budget/               # BudgetScreens (monthly limits & category meters)
    │   ├── transactions/         # AddTransactionScreen & TransactionsHistoryScreen
    │   ├── invoices/             # InvoiceScreens & CustomerAndProfileScreens
    │   ├── auth/                 # AuthScreens (PIN lock & guest onboarding)
    │   └── settings/             # SettingsScreens (currencies, themes, backups)
    └── theme/                    # Material 3 typography and dynamic colors
```

 For full system design, financial calculation formulas, PDF coordinate layouts, and backup security flows, see **[SYSTEM_DESIGN.md](SYSTEM_DESIGN.md)**, **[ARCHITECTURE.md](ARCHITECTURE.md)**, and **[USER_MANUAL.md](USER_MANUAL.md)**.

---

## Security & Privacy Practices

* **Fixed-Point Financial Integrity:** Eliminates floating-point calculation errors (`$0.10 + $0.20 = $0.30`).
* **Zero Telemetry:** No third-party ad networks, no analytics trackers, no selling of transaction logs.
* **Sandboxed File Sharing:** Invoice PDFs are shared using Android's secure `FileProvider` with temporary read-only permissions.

---

## Contributing

Contributions, bug reports, and suggestions are welcome!
1. Fork the Project.
2. Create your Feature Branch (`git checkout -b feature/NewFeature`).
3. Commit your Changes (`git commit -m 'Add NewFeature'`).
4. Push to the Branch (`git push origin feature/NewFeature`).
5. Open a Pull Request.

---

## License

Distributed under the **MIT License**. See `LICENSE` for more information.
