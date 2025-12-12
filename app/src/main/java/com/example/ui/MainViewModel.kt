package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupAndExportManager
import com.example.data.db.AppDatabase
import com.example.data.db.BudgetEntity
import com.example.data.db.BusinessProfileEntity
import com.example.data.db.CategoryEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.InvoiceEntity
import com.example.data.db.InvoiceItemEntity
import com.example.data.db.InvoicePaymentEntity
import com.example.data.db.RecurringRuleEntity
import com.example.data.db.SavingsContributionEntity
import com.example.data.db.SavingsGoalEntity
import com.example.data.db.TransactionEntity
import com.example.data.prefs.AppPreferences
import com.example.domain.ai.SmartAiAssist
import com.example.domain.calc.InvoiceCalculator
import com.example.domain.calc.RecurrenceEngine
import com.example.domain.model.Budget
import com.example.domain.model.BusinessProfile
import com.example.domain.model.Category
import com.example.domain.model.Customer
import com.example.domain.model.DisplayStatus
import com.example.domain.model.Frequency
import com.example.domain.model.Invoice
import com.example.domain.model.InvoiceItem
import com.example.domain.model.InvoiceStatus
import com.example.domain.model.InvoiceTemplate
import com.example.domain.model.Money
import com.example.domain.model.SavingsGoal
import com.example.domain.model.Transaction
import com.example.domain.model.TransactionType
import com.example.pdf.InvoicePdfEngine
import com.example.security.AppLockManager
import com.example.security.PinManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val db = AppDatabase.getInstance(application)

    // User Session
    val userId: StateFlow<String> = prefs.userIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "local_user")

    val userName: StateFlow<String> = prefs.userNameFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "User")

    val userEmail: StateFlow<String> = prefs.userEmailFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val isSignedIn: StateFlow<Boolean> = prefs.isSignedInFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isOnboardingCompleted: StateFlow<Boolean> = prefs.onboardingCompletedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val currency: StateFlow<String> = prefs.currencyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "PKR")

    val isAppLockEnabled: StateFlow<Boolean> = prefs.appLockEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val pinHash: StateFlow<String?> = prefs.pinHashFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val pinSalt: StateFlow<String?> = prefs.pinSaltFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isBiometricEnabled: StateFlow<Boolean> = prefs.biometricEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val autoLockTimeoutSec: StateFlow<Int> = prefs.autoLockTimeoutSecFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 60)

    val failedPinAttempts: StateFlow<Int> = prefs.failedPinAttemptsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val lockoutUntilTimestamp: StateFlow<Long> = prefs.lockoutUntilTimestampFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val themeMode: StateFlow<String> = prefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "SYSTEM")

    val isLocked: StateFlow<Boolean> = AppLockManager.isLocked

    // Current Selected Month (defaults to current system month)
    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    val currentMonthName: StateFlow<String> = _selectedMonth.map { ym ->
        ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.getDefault()))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "Current Month")

    // Database Flows
    val transactions: StateFlow<List<Transaction>> = userId.flatMapLatest { uid ->
        db.transactionDao().getAllTransactions(uid).map { list ->
            list.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = userId.flatMapLatest { uid ->
        db.categoryDao().getCategories(uid).map { list ->
            list.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<Budget>> = userId.flatMapLatest { uid ->
        db.budgetDao().getBudgets(uid).map { list ->
            list.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoal>> = userId.flatMapLatest { uid ->
        db.savingsGoalDao().getGoals(uid).map { list ->
            list.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<Invoice>> = userId.flatMapLatest { uid ->
        db.invoiceDao().getInvoices(uid).map { list ->
            list.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<Customer>> = userId.flatMapLatest { uid ->
        db.customerDao().getCustomers(uid).map { list ->
            list.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val businessProfile: StateFlow<BusinessProfile?> = userId.flatMapLatest { uid ->
        db.businessProfileDao().getProfile(uid).map { it?.toDomain() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Current Month Filtered Transactions
    val monthTransactions: StateFlow<List<Transaction>> = combine(transactions, selectedMonth) { txs, ym ->
        val startDay = ym.atDay(1).toEpochDay()
        val endDay = ym.atEndOfMonth().toEpochDay()
        txs.filter { it.dateEpochDay in startDay..endDay }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Financial Overview Aggregates
    val totalIncome: StateFlow<Money> = combine(monthTransactions, currency) { txs, cur ->
        val total = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
        Money(total, cur)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Money(0L, "PKR"))

    val totalExpenses: StateFlow<Money> = combine(monthTransactions, currency) { txs, cur ->
        val total = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
        Money(total, cur)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Money(0L, "PKR"))

    val netRemaining: StateFlow<Money> = combine(totalIncome, totalExpenses, currency) { inc, exp, cur ->
        Money(inc.minorUnits - exp.minorUnits, cur)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Money(0L, "PKR"))

    // Overall & Category Budgets
    val overallBudget: StateFlow<Budget?> = budgets.map { list ->
        list.find { it.categoryId == null }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val categorySpending: StateFlow<List<Pair<String, Long>>> = monthTransactions.map { txs ->
        txs.filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryName }
            .map { (catName, items) -> catName to items.sumOf { it.amountMinor } }
            .sortedByDescending { it.second }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryBudgetsWithSpent: StateFlow<List<Pair<Budget, Long>>> = combine(budgets, categorySpending) { budList, catSpends ->
        val spendMap = catSpends.toMap()
        budList.filter { it.categoryId != null }.map { b ->
            val spent = spendMap[b.categoryName ?: b.name] ?: 0L
            b to spent
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Overdue Invoices Count
    val overdueInvoicesCount: StateFlow<Int> = invoices.map { list ->
        val today = LocalDate.now().toEpochDay()
        list.count { it.getDisplayStatus(today) == DisplayStatus.OVERDUE }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Deterministic Spending Insights
    val insights: StateFlow<List<String>> = combine(
        totalIncome,
        totalExpenses,
        categorySpending,
        overallBudget,
        monthTransactions
    ) { inc, exp, catTotals, ob, txs ->
        val budgetRem = ob?.let { Money(it.amountMinor - exp.minorUnits, exp.currency) }
        SmartAiAssist.generateDeterministicInsights(
            incomeTotal = inc,
            expenseTotal = exp,
            categoryTotals = catTotals,
            budgetRemaining = budgetRem,
            totalCount = txs.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Undo buffer for deleted transaction
    private var lastDeletedTransaction: TransactionEntity? = null

    init {
        // Run recurring catchup on startup
        viewModelScope.launch(Dispatchers.IO) {
            val uid = prefs.userIdFlow.first()
            RecurrenceEngine.runCatchUp(db, uid)
            // Seed defaults if needed
            if (db.categoryDao().count(uid) == 0) {
                AppDatabase.seedDefaultData(db, uid)
            }
        }
    }

    // --- Actions ---

    fun onResumeCheck() {
        viewModelScope.launch(Dispatchers.IO) {
            val isEnabled = prefs.appLockEnabledFlow.first()
            val timeout = prefs.autoLockTimeoutSecFlow.first()
            AppLockManager.onAppForegrounded(timeout, isEnabled)
            RecurrenceEngine.runCatchUp(db, userId.value)
        }
    }

    fun onPauseCheck() {
        AppLockManager.onAppBackgrounded()
    }

    fun unlockApp() {
        AppLockManager.unlock()
    }

    fun lockApp() {
        AppLockManager.lock()
    }

    fun signInLocalOnly() {
        viewModelScope.launch {
            prefs.setSession("local_user", "", "User", true)
        }
    }

    fun completeOnboarding(chosenCurrency: String, budgetMinor: Long?, pin: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setCurrency(chosenCurrency)
            prefs.setOnboardingCompleted(true)
            if (budgetMinor != null && budgetMinor > 0) {
                db.budgetDao().insert(
                    BudgetEntity(
                        budgetId = UUID.randomUUID().toString(),
                        userId = userId.value,
                        name = "Overall Budget",
                        amountMinor = budgetMinor,
                        currency = chosenCurrency,
                        categoryId = null,
                        startDateEpochDay = LocalDate.now().toEpochDay()
                    )
                )
            }
            if (pin != null && pin.length >= 4) {
                val salt = PinManager.generateSalt()
                val hash = PinManager.hashPin(pin, salt)
                prefs.setPin(hash, salt)
            }
        }
    }

    fun saveTransaction(
        type: TransactionType,
        amountMinor: Long,
        categoryId: String,
        categoryName: String,
        categoryIcon: String,
        description: String,
        dateEpochDay: Long,
        paymentMethod: String,
        note: String,
        recurringFrequency: Frequency?,
        existingId: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val txId = existingId ?: UUID.randomUUID().toString()
            var recurringRuleId: String? = null

            if (recurringFrequency != null && existingId == null) {
                val ruleId = UUID.randomUUID().toString()
                recurringRuleId = ruleId
                val nextDue = when (recurringFrequency) {
                    Frequency.DAILY -> LocalDate.ofEpochDay(dateEpochDay).plusDays(1).toEpochDay()
                    Frequency.WEEKLY -> LocalDate.ofEpochDay(dateEpochDay).plusWeeks(1).toEpochDay()
                    Frequency.MONTHLY -> LocalDate.ofEpochDay(dateEpochDay).plusMonths(1).toEpochDay()
                    Frequency.YEARLY -> LocalDate.ofEpochDay(dateEpochDay).plusYears(1).toEpochDay()
                }
                db.recurringDao().insert(
                    RecurringRuleEntity(
                        ruleId = ruleId,
                        userId = userId.value,
                        type = type,
                        amountMinor = amountMinor,
                        currency = currency.value,
                        categoryId = categoryId,
                        description = description,
                        paymentMethod = paymentMethod,
                        frequency = recurringFrequency,
                        startDateEpochDay = dateEpochDay,
                        nextDueDateEpochDay = nextDue
                    )
                )
            }

            val entity = TransactionEntity(
                transactionId = txId,
                userId = userId.value,
                type = type,
                amountMinor = amountMinor,
                currency = currency.value,
                categoryId = categoryId,
                categoryName = categoryName,
                categoryIcon = categoryIcon,
                description = description,
                dateEpochDay = dateEpochDay,
                paymentMethod = paymentMethod,
                note = note,
                recurringRuleId = recurringRuleId
            )
            db.transactionDao().insert(entity)
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.transactionDao().getTransactionById(transactionId)
            if (existing != null) {
                lastDeletedTransaction = existing
                db.transactionDao().delete(transactionId)
            }
        }
    }

    fun undoDeleteTransaction() {
        viewModelScope.launch(Dispatchers.IO) {
            lastDeletedTransaction?.let {
                db.transactionDao().insert(it)
                lastDeletedTransaction = null
            }
        }
    }

    fun saveBudget(name: String, amountMinor: Long, categoryId: String?, categoryName: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            db.budgetDao().insert(
                BudgetEntity(
                    budgetId = UUID.randomUUID().toString(),
                    userId = userId.value,
                    name = name,
                    amountMinor = amountMinor,
                    currency = currency.value,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    startDateEpochDay = LocalDate.now().toEpochDay()
                )
            )
        }
    }

    fun deleteBudget(budgetId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.budgetDao().delete(budgetId)
        }
    }

    fun saveGoal(name: String, targetMinor: Long, currentMinor: Long, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.savingsGoalDao().insert(
                SavingsGoalEntity(
                    goalId = UUID.randomUUID().toString(),
                    userId = userId.value,
                    name = name,
                    targetMinor = targetMinor,
                    currentMinor = currentMinor,
                    currency = currency.value,
                    note = note
                )
            )
        }
    }

    fun addGoalContribution(goalId: String, amountMinor: Long, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val goal = db.savingsGoalDao().getGoal(goalId)
            if (goal != null) {
                db.savingsGoalDao().insertContribution(
                    SavingsContributionEntity(
                        contributionId = UUID.randomUUID().toString(),
                        goalId = goalId,
                        amountMinor = amountMinor,
                        dateEpochDay = LocalDate.now().toEpochDay(),
                        note = note
                    )
                )
                db.savingsGoalDao().update(
                    goal.copy(currentMinor = goal.currentMinor + amountMinor)
                )
            }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.savingsGoalDao().delete(goalId)
        }
    }

    fun saveCustomer(name: String, company: String, email: String, phone: String, address: String, notes: String): Customer {
        val custId = UUID.randomUUID().toString()
        val customer = Customer(
            customerId = custId,
            userId = userId.value,
            name = name,
            company = company,
            email = email,
            phone = phone,
            address = address,
            notes = notes
        )
        viewModelScope.launch(Dispatchers.IO) {
            db.customerDao().insert(
                CustomerEntity(
                    customerId = custId,
                    userId = userId.value,
                    name = name,
                    company = company,
                    email = email,
                    phone = phone,
                    address = address,
                    notes = notes
                )
            )
        }
        return customer
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customerDao().archive(customerId)
        }
    }

    fun saveBusinessProfile(profile: BusinessProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            db.businessProfileDao().insertOrUpdate(
                BusinessProfileEntity(
                    userId = userId.value,
                    businessName = profile.businessName,
                    ownerName = profile.ownerName,
                    email = profile.email,
                    phone = profile.phone,
                    address = profile.address,
                    website = profile.website,
                    taxNumber = profile.taxNumber,
                    paymentInstructions = profile.paymentInstructions
                )
            )
        }
    }

    fun saveInvoice(
        invoiceNumber: String,
        customerId: String,
        invoiceDateEpochDay: Long,
        dueDateEpochDay: Long,
        template: InvoiceTemplate,
        items: List<InvoiceItem>,
        notes: String,
        paymentInstructions: String,
        existingInvoiceId: String? = null
    ): Invoice {
        val invId = existingInvoiceId ?: UUID.randomUUID().toString()
        val totals = InvoiceCalculator.calculate(items, currency.value)

        val inv = Invoice(
            invoiceId = invId,
            userId = userId.value,
            customerId = customerId,
            invoiceNumber = invoiceNumber,
            invoiceDateEpochDay = invoiceDateEpochDay,
            dueDateEpochDay = dueDateEpochDay,
            currency = currency.value,
            status = InvoiceStatus.DRAFT,
            subtotalMinor = totals.subtotal.minorUnits,
            discountMinor = totals.discountTotal.minorUnits,
            taxMinor = totals.taxTotal.minorUnits,
            totalMinor = totals.total.minorUnits,
            notes = notes,
            paymentInstructions = paymentInstructions,
            template = template
        )

        viewModelScope.launch(Dispatchers.IO) {
            db.invoiceDao().insertInvoice(
                InvoiceEntity(
                    invoiceId = invId,
                    userId = userId.value,
                    customerId = customerId,
                    invoiceNumber = invoiceNumber,
                    invoiceDateEpochDay = invoiceDateEpochDay,
                    dueDateEpochDay = dueDateEpochDay,
                    currency = currency.value,
                    status = InvoiceStatus.DRAFT,
                    subtotalMinor = totals.subtotal.minorUnits,
                    discountMinor = totals.discountTotal.minorUnits,
                    taxMinor = totals.taxTotal.minorUnits,
                    totalMinor = totals.total.minorUnits,
                    notes = notes,
                    paymentInstructions = paymentInstructions,
                    template = template
                )
            )
            // Insert items
            db.invoiceDao().deleteItemsForInvoice(invId)
            db.invoiceDao().insertItems(
                items.mapIndexed { idx, itm ->
                    InvoiceItemEntity(
                        itemId = itm.itemId.ifBlank { UUID.randomUUID().toString() },
                        invoiceId = invId,
                        position = idx,
                        description = itm.description,
                        quantityMilli = itm.quantityMilli,
                        unitPriceMinor = itm.unitPriceMinor,
                        discountBps = itm.discountBps,
                        taxBps = itm.taxBps,
                        taxName = itm.taxName
                    )
                }
            )
        }
        return inv
    }

    fun recordInvoicePayment(invoiceId: String, amountMinor: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val inv = db.invoiceDao().getInvoiceById(invoiceId)
            if (inv != null) {
                db.invoiceDao().insertPayment(
                    InvoicePaymentEntity(
                        paymentId = UUID.randomUUID().toString(),
                        invoiceId = invoiceId,
                        amountMinor = amountMinor,
                        dateEpochDay = LocalDate.now().toEpochDay()
                    )
                )
                val newPaid = inv.amountPaidMinor + amountMinor
                val newStatus = when {
                    newPaid >= inv.totalMinor -> InvoiceStatus.PAID
                    newPaid > 0 -> InvoiceStatus.PARTIALLY_PAID
                    else -> inv.status
                }
                db.invoiceDao().updateInvoice(
                    inv.copy(
                        amountPaidMinor = newPaid,
                        status = newStatus
                    )
                )
            }
        }
    }

    fun duplicateInvoice(invoiceId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.invoiceDao().getInvoiceById(invoiceId) ?: return@launch
            val items = db.invoiceDao().getInvoiceItemsSync(invoiceId)
            val settings = db.invoiceSettingsDao().getSettingsSync(userId.value)
            val nextNum = (settings?.nextNumber ?: 1) + 1
            val nextFormatted = settings?.formatNextNumber(nextNum) ?: "INV-${nextNum.toString().padStart(4, '0')}"
            db.invoiceSettingsDao().insertOrUpdate(settings?.copy(nextNumber = nextNum + 1) ?: return@launch)

            val newId = UUID.randomUUID().toString()
            val newInvoice = existing.copy(
                invoiceId = newId,
                invoiceNumber = nextFormatted,
                invoiceDateEpochDay = LocalDate.now().toEpochDay(),
                dueDateEpochDay = LocalDate.now().plusDays(14).toEpochDay(),
                status = InvoiceStatus.DRAFT,
                amountPaidMinor = 0L
            )
            db.invoiceDao().insertInvoice(newInvoice)
            db.invoiceDao().insertItems(
                items.map {
                    it.copy(itemId = UUID.randomUUID().toString(), invoiceId = newId)
                }
            )
        }
    }

    fun deleteInvoice(invoiceId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.invoiceDao().deleteInvoice(invoiceId)
            db.invoiceDao().deleteItemsForInvoice(invoiceId)
        }
    }

    suspend fun getInvoiceItems(invoiceId: String): List<InvoiceItem> = withContext(Dispatchers.IO) {
        db.invoiceDao().getInvoiceItemsSync(invoiceId).map { it.toDomain() }
    }

    suspend fun generateInvoicePdf(invoice: Invoice): Pair<File, Bitmap?> = withContext(Dispatchers.IO) {
        val items = db.invoiceDao().getInvoiceItemsSync(invoice.invoiceId).map { it.toDomain() }
        val customer = db.customerDao().getCustomerById(invoice.customerId)?.toDomain()
        val profile = db.businessProfileDao().getProfileSync(userId.value)?.toDomain()
        val file = InvoicePdfEngine.generateInvoicePdf(getApplication(), invoice, items, customer, profile)
        val bitmap = InvoicePdfEngine.renderPdfPageToBitmap(file)
        file to bitmap
    }

    suspend fun generateMonthlyReportPdf(): File = withContext(Dispatchers.IO) {
        val monthName = currentMonthName.value
        val topCat = categorySpending.value.firstOrNull()?.first ?: "General"
        val budUsed = overallBudget.value?.let { b ->
            if (b.amountMinor > 0) ((totalExpenses.value.minorUnits.toDouble() / b.amountMinor) * 100).toInt() else 0
        } ?: 0

        InvoicePdfEngine.generateMonthlyReportPdf(
            context = getApplication(),
            monthName = monthName,
            incomeTotal = totalIncome.value,
            expenseTotal = totalExpenses.value,
            netTotal = netRemaining.value,
            topCategory = topCat,
            budgetUsedPct = budUsed,
            savingsTotal = Money(savingsGoals.value.sumOf { it.currentMinor }, currency.value)
        )
    }

    fun setCurrency(newCurrency: String) {
        viewModelScope.launch { prefs.setCurrency(newCurrency) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setBiometric(enabled: Boolean) {
        viewModelScope.launch { prefs.setBiometricEnabled(enabled) }
    }

    fun removeAppLock() {
        viewModelScope.launch { prefs.removePin() }
    }

    fun signOut() {
        viewModelScope.launch {
            prefs.signOut()
        }
    }

    fun deleteAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = userId.value
            db.transactionDao().deleteAll(uid)
            db.budgetDao().deleteAll(uid)
            prefs.clearAll()
        }
    }

    // Mapping Extensions
    private fun TransactionEntity.toDomain() = Transaction(
        transactionId = transactionId,
        userId = userId,
        type = type,
        amountMinor = amountMinor,
        currency = currency,
        categoryId = categoryId,
        categoryName = categoryName,
        categoryIcon = categoryIcon,
        description = description,
        dateEpochDay = dateEpochDay,
        paymentMethod = paymentMethod,
        note = note,
        receiptUri = receiptUri,
        recurringRuleId = recurringRuleId,
        occurrenceDateEpochDay = occurrenceDateEpochDay,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun CategoryEntity.toDomain() = Category(
        categoryId = categoryId,
        userId = userId,
        name = name,
        type = type,
        iconKey = iconKey,
        isDefault = isDefault,
        isHidden = isHidden
    )

    private fun BudgetEntity.toDomain() = Budget(
        budgetId = budgetId,
        userId = userId,
        name = name,
        amountMinor = amountMinor,
        currency = currency,
        categoryId = categoryId,
        categoryName = categoryName,
        startDateEpochDay = startDateEpochDay,
        alertThresholdPct = alertThresholdPct
    )

    private fun SavingsGoalEntity.toDomain() = SavingsGoal(
        goalId = goalId,
        userId = userId,
        name = name,
        targetMinor = targetMinor,
        currentMinor = currentMinor,
        currency = currency,
        targetDateEpochDay = targetDateEpochDay,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun InvoiceEntity.toDomain() = Invoice(
        invoiceId = invoiceId,
        userId = userId,
        customerId = customerId,
        invoiceNumber = invoiceNumber,
        invoiceDateEpochDay = invoiceDateEpochDay,
        dueDateEpochDay = dueDateEpochDay,
        currency = currency,
        status = status,
        subtotalMinor = subtotalMinor,
        discountMinor = discountMinor,
        taxMinor = taxMinor,
        totalMinor = totalMinor,
        amountPaidMinor = amountPaidMinor,
        notes = notes,
        paymentInstructions = paymentInstructions,
        template = template,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun InvoiceItemEntity.toDomain() = InvoiceItem(
        itemId = itemId,
        invoiceId = invoiceId,
        position = position,
        description = description,
        quantityMilli = quantityMilli,
        unitPriceMinor = unitPriceMinor,
        discountBps = discountBps,
        discountFixedMinor = discountFixedMinor,
        taxName = taxName,
        taxBps = taxBps,
        lineTotalMinor = lineTotalMinor
    )

    private fun CustomerEntity.toDomain() = Customer(
        customerId = customerId,
        userId = userId,
        name = name,
        company = company,
        email = email,
        phone = phone,
        address = address,
        notes = notes,
        isArchived = isArchived,
        createdAt = createdAt
    )

    private fun BusinessProfileEntity.toDomain() = BusinessProfile(
        userId = userId,
        businessName = businessName,
        ownerName = ownerName,
        email = email,
        phone = phone,
        address = address,
        website = website,
        taxNumber = taxNumber,
        logoUri = logoUri,
        defaultCurrency = defaultCurrency,
        paymentInstructions = paymentInstructions,
        accentColor = accentColor
    )
}
