package com.example

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.backup.BackupAndExportManager
import com.example.domain.model.Invoice
import com.example.domain.model.InvoiceItem
import com.example.domain.model.Transaction
import com.example.domain.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.components.AppBottomBar
import com.example.ui.components.NavigationTab
import com.example.ui.screens.auth.LockScreen
import com.example.ui.screens.auth.OnboardingScreen
import com.example.ui.screens.auth.SignInScreen
import com.example.ui.screens.budget.BudgetScreen
import com.example.ui.screens.budget.InsightsScreen
import com.example.ui.screens.budget.SavingsGoalsScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.invoices.BusinessProfileScreen
import com.example.ui.screens.invoices.CustomersScreen
import com.example.ui.screens.invoices.InvoiceDetailScreen
import com.example.ui.screens.invoices.InvoiceEditorScreen
import com.example.ui.screens.invoices.InvoicePreviewScreen
import com.example.ui.screens.invoices.InvoicesListScreen
import com.example.ui.screens.settings.MonthlyReportScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.transactions.AddTransactionScreen
import com.example.ui.screens.transactions.TransactionDetailScreen
import com.example.ui.screens.transactions.TransactionsHistoryScreen
import com.example.ui.theme.SmartMoneyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val isDark = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            SmartMoneyTheme(darkTheme = isDark) {
                MainAppContent(viewModel = viewModel)
            }
        }
    }
}

enum class ScreenRoute {
    SIGN_IN,
    ONBOARDING,
    LOCK,
    MAIN_TABS,
    ADD_TRANSACTION,
    TRANSACTION_DETAIL,
    INVOICE_EDITOR,
    INVOICE_PREVIEW,
    INVOICE_DETAIL,
    CUSTOMERS,
    BUSINESS_PROFILE,
    SAVINGS_GOALS,
    INSIGHTS,
    MONTHLY_REPORT
}

@Composable
fun MainAppContent(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResumeCheck()
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.onPauseCheck()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
    val isOnboardingCompleted by viewModel.isOnboardingCompleted.collectAsStateWithLifecycle()
    val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val pinHash by viewModel.pinHash.collectAsStateWithLifecycle()
    val pinSalt by viewModel.pinSalt.collectAsStateWithLifecycle()
    val failedPinAttempts by viewModel.failedPinAttempts.collectAsStateWithLifecycle()
    val lockoutUntilTimestamp by viewModel.lockoutUntilTimestamp.collectAsStateWithLifecycle()

    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val currentMonthName by viewModel.currentMonthName.collectAsStateWithLifecycle()

    val totalIncome by viewModel.totalIncome.collectAsStateWithLifecycle()
    val totalExpenses by viewModel.totalExpenses.collectAsStateWithLifecycle()
    val netRemaining by viewModel.netRemaining.collectAsStateWithLifecycle()
    val overallBudget by viewModel.overallBudget.collectAsStateWithLifecycle()
    val categoryBudgetsWithSpent by viewModel.categoryBudgetsWithSpent.collectAsStateWithLifecycle()
    val categorySpending by viewModel.categorySpending.collectAsStateWithLifecycle()
    val overdueInvoicesCount by viewModel.overdueInvoicesCount.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()

    val isBiometricEnabledVal by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()
    val autoLockTimeoutSecVal by viewModel.autoLockTimeoutSec.collectAsStateWithLifecycle()
    val themeModeVal by viewModel.themeMode.collectAsStateWithLifecycle()

    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(NavigationTab.HOME) }
    var currentRoute by remember { mutableStateOf(ScreenRoute.MAIN_TABS) }

    // Navigation sub-states
    var activeTransactionId by remember { mutableStateOf<String?>(null) }
    var activeInvoiceId by remember { mutableStateOf<String?>(null) }
    var initialAddTxType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var previewInvoice by remember { mutableStateOf<Invoice?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewPdfFile by remember { mutableStateOf<File?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Determine entry screen
    val effectiveRoute = when {
        !isSignedIn -> ScreenRoute.SIGN_IN
        !isOnboardingCompleted -> ScreenRoute.ONBOARDING
        isAppLockEnabled && isLocked -> ScreenRoute.LOCK
        else -> currentRoute
    }

    when (effectiveRoute) {
        ScreenRoute.SIGN_IN -> {
            SignInScreen(
                onGoogleSignInClick = {
                    viewModel.signInLocalOnly()
                },
                onLocalModeClick = {
                    viewModel.signInLocalOnly()
                }
            )
        }

        ScreenRoute.ONBOARDING -> {
            OnboardingScreen(
                onFinished = { chosenCurrency, budgetMinor, pin ->
                    viewModel.completeOnboarding(chosenCurrency, budgetMinor, pin)
                }
            )
        }

        ScreenRoute.LOCK -> {
            LockScreen(
                storedPinHash = pinHash ?: "",
                storedPinSalt = pinSalt ?: "",
                failedAttempts = failedPinAttempts,
                lockoutUntilTimestamp = lockoutUntilTimestamp,
                onUnlockSuccess = {
                    viewModel.unlockApp()
                },
                onSignOutReset = {
                    viewModel.removeAppLock()
                    viewModel.unlockApp()
                    viewModel.signOut()
                }
            )
        }

        ScreenRoute.ADD_TRANSACTION -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            val existingTx = activeTransactionId?.let { id -> transactions.find { it.transactionId == id } }
            AddTransactionScreen(
                initialType = initialAddTxType,
                currency = currency,
                categories = categories,
                existingTransaction = existingTx,
                onSaveTransaction = { type, amountMinor, catId, catName, catIcon, desc, date, payment, note, freq, addAnother ->
                    viewModel.saveTransaction(
                        type = type,
                        amountMinor = amountMinor,
                        categoryId = catId,
                        categoryName = catName,
                        categoryIcon = catIcon,
                        description = desc,
                        dateEpochDay = date,
                        paymentMethod = payment,
                        note = note,
                        recurringFrequency = freq,
                        existingId = existingTx?.transactionId
                    )
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = if (type == TransactionType.EXPENSE) "Expense added." else "Income added.",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoDeleteTransaction()
                        }
                    }
                    if (!addAnother) {
                        currentRoute = ScreenRoute.MAIN_TABS
                    }
                },
                onClose = { currentRoute = ScreenRoute.MAIN_TABS }
            )
        }

        ScreenRoute.TRANSACTION_DETAIL -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            val tx = transactions.find { it.transactionId == activeTransactionId }
            if (tx != null) {
                TransactionDetailScreen(
                    transaction = tx,
                    onBack = { currentRoute = ScreenRoute.MAIN_TABS },
                    onEdit = { currentRoute = ScreenRoute.ADD_TRANSACTION },
                    onDuplicate = {
                        viewModel.saveTransaction(
                            type = tx.type,
                            amountMinor = tx.amountMinor,
                            categoryId = tx.categoryId,
                            categoryName = tx.categoryName,
                            categoryIcon = tx.categoryIcon,
                            description = tx.description,
                            dateEpochDay = tx.dateEpochDay,
                            paymentMethod = tx.paymentMethod,
                            note = tx.note,
                            recurringFrequency = null
                        )
                        currentRoute = ScreenRoute.MAIN_TABS
                    },
                    onDelete = {
                        viewModel.deleteTransaction(tx.transactionId)
                        currentRoute = ScreenRoute.MAIN_TABS
                        scope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = "Transaction deleted.",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                viewModel.undoDeleteTransaction()
                            }
                        }
                    }
                )
            } else {
                currentRoute = ScreenRoute.MAIN_TABS
            }
        }

        ScreenRoute.INVOICE_EDITOR -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            val existingInv = activeInvoiceId?.let { id -> invoices.find { it.invoiceId == id } }
            var existingItems by remember { mutableStateOf<List<InvoiceItem>>(emptyList()) }
            LaunchedEffect(existingInv) {
                if (existingInv != null) {
                    existingItems = viewModel.getInvoiceItems(existingInv.invoiceId)
                }
            }

            InvoiceEditorScreen(
                suggestedInvoiceNumber = "INV-${(invoices.size + 1).toString().padStart(4, '0')}",
                customers = customers,
                currency = currency,
                initialInvoice = existingInv,
                initialItems = existingItems,
                onSaveInvoice = { invNum, custId, invDate, dueDate, tmpl, items, notes, payment, previewNow ->
                    val savedInv = viewModel.saveInvoice(
                        invoiceNumber = invNum,
                        customerId = custId,
                        invoiceDateEpochDay = invDate,
                        dueDateEpochDay = dueDate,
                        template = tmpl,
                        items = items,
                        notes = notes,
                        paymentInstructions = payment,
                        existingInvoiceId = existingInv?.invoiceId
                    )
                    if (previewNow) {
                        previewInvoice = savedInv
                        scope.launch {
                            val (file, bmp) = viewModel.generateInvoicePdf(savedInv)
                            previewPdfFile = file
                            previewBitmap = bmp
                            currentRoute = ScreenRoute.INVOICE_PREVIEW
                        }
                    } else {
                        currentRoute = ScreenRoute.MAIN_TABS
                    }
                },
                onAddNewCustomer = { cName, cEmail, cPhone ->
                    viewModel.saveCustomer(cName, "", cEmail, cPhone, "", "")
                },
                onBack = { currentRoute = ScreenRoute.MAIN_TABS }
            )
        }

        ScreenRoute.INVOICE_PREVIEW -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            val inv = previewInvoice
            if (inv != null) {
                InvoicePreviewScreen(
                    invoice = inv,
                    previewBitmap = previewBitmap,
                    onBack = { currentRoute = ScreenRoute.MAIN_TABS },
                    onEdit = { currentRoute = ScreenRoute.INVOICE_EDITOR },
                    onGeneratePdf = {
                        scope.launch {
                            val (f, b) = viewModel.generateInvoicePdf(inv)
                            previewPdfFile = f
                            previewBitmap = b
                        }
                    },
                    onShare = {
                        previewPdfFile?.let { file ->
                            BackupAndExportManager.shareFile(
                                context,
                                file,
                                "application/pdf",
                                "Share Invoice ${inv.invoiceNumber}"
                            )
                        }
                    },
                    onMarkPaid = {
                        viewModel.recordInvoicePayment(inv.invoiceId, inv.totalMinor)
                        currentRoute = ScreenRoute.MAIN_TABS
                    }
                )
            } else {
                currentRoute = ScreenRoute.MAIN_TABS
            }
        }

        ScreenRoute.INVOICE_DETAIL -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            val inv = invoices.find { it.invoiceId == activeInvoiceId }
            var invItems by remember { mutableStateOf<List<InvoiceItem>>(emptyList()) }
            LaunchedEffect(inv) {
                if (inv != null) {
                    invItems = viewModel.getInvoiceItems(inv.invoiceId)
                }
            }
            if (inv != null) {
                val cust = customers.find { it.customerId == inv.customerId }
                InvoiceDetailScreen(
                    invoice = inv,
                    customer = cust,
                    items = invItems,
                    onBack = { currentRoute = ScreenRoute.MAIN_TABS },
                    onEdit = {
                        activeInvoiceId = inv.invoiceId
                        currentRoute = ScreenRoute.INVOICE_EDITOR
                    },
                    onDuplicate = {
                        viewModel.duplicateInvoice(inv.invoiceId)
                        currentRoute = ScreenRoute.MAIN_TABS
                    },
                    onPreviewPdf = {
                        previewInvoice = inv
                        scope.launch {
                            val (file, bmp) = viewModel.generateInvoicePdf(inv)
                            previewPdfFile = file
                            previewBitmap = bmp
                            currentRoute = ScreenRoute.INVOICE_PREVIEW
                        }
                    },
                    onSharePdf = {
                        scope.launch {
                            val (file, _) = viewModel.generateInvoicePdf(inv)
                            BackupAndExportManager.shareFile(
                                context,
                                file,
                                "application/pdf",
                                "Share Invoice ${inv.invoiceNumber}"
                            )
                        }
                    },
                    onRecordPayment = { amount ->
                        viewModel.recordInvoicePayment(inv.invoiceId, amount)
                    },
                    onGeneratePaymentReminder = { },
                    onDelete = {
                        viewModel.deleteInvoice(inv.invoiceId)
                        currentRoute = ScreenRoute.MAIN_TABS
                    }
                )
            } else {
                currentRoute = ScreenRoute.MAIN_TABS
            }
        }

        ScreenRoute.CUSTOMERS -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            CustomersScreen(
                customers = customers,
                onBack = { currentRoute = ScreenRoute.MAIN_TABS },
                onSaveCustomer = { n, c, e, p, a, notes ->
                    viewModel.saveCustomer(n, c, e, p, a, notes)
                },
                onDeleteCustomer = { viewModel.deleteCustomer(it) }
            )
        }

        ScreenRoute.BUSINESS_PROFILE -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            BusinessProfileScreen(
                initialProfile = businessProfile ?: com.example.domain.model.BusinessProfile(
                    userId = viewModel.userId.value,
                    businessName = "My Business",
                    ownerName = "Owner",
                    defaultCurrency = currency
                ),
                onBack = { currentRoute = ScreenRoute.MAIN_TABS },
                onSave = { updated ->
                    viewModel.saveBusinessProfile(updated)
                    currentRoute = ScreenRoute.MAIN_TABS
                }
            )
        }

        ScreenRoute.SAVINGS_GOALS -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            SavingsGoalsScreen(
                goals = savingsGoals,
                currency = currency,
                onBack = { currentRoute = ScreenRoute.MAIN_TABS },
                onAddGoal = { n, t, c, note -> viewModel.saveGoal(n, t, c, note) },
                onAddContribution = { gId, amt, note -> viewModel.addGoalContribution(gId, amt, note) },
                onDeleteGoal = { viewModel.deleteGoal(it) }
            )
        }

        ScreenRoute.INSIGHTS -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            InsightsScreen(
                categorySpending = categorySpending,
                totalExpense = totalExpenses,
                totalIncome = totalIncome,
                insights = insights,
                onBack = { currentRoute = ScreenRoute.MAIN_TABS }
            )
        }

        ScreenRoute.MONTHLY_REPORT -> {
            BackHandler { currentRoute = ScreenRoute.MAIN_TABS }
            val topCategoryName = categorySpending.firstOrNull()?.first ?: "None"
            val budgetUsedPct = overallBudget?.let { b ->
                if (b.amountMinor > 0) ((totalExpenses.minorUnits.toDouble() / b.amountMinor) * 100).toInt() else 0
            } ?: 0

            MonthlyReportScreen(
                monthName = currentMonthName,
                incomeTotal = totalIncome,
                expenseTotal = totalExpenses,
                netRemaining = netRemaining,
                topCategory = topCategoryName,
                budgetUsedPct = budgetUsedPct,
                savingsTotal = com.example.domain.model.Money(savingsGoals.sumOf { it.currentMinor }, currency),
                onBack = { currentRoute = ScreenRoute.MAIN_TABS },
                onShareText = {
                    val summaryText = """
                        $currentMonthName FINANCIAL SUMMARY
                        Income: ${totalIncome.format()}
                        Expenses: ${totalExpenses.format()}
                        Net: ${netRemaining.format()}
                        Top Category: $topCategoryName
                        Budget Used: $budgetUsedPct%
                    """.trimIndent()
                    val summaryFile = File(context.cacheDir, "summary.txt").apply { writeText(summaryText) }
                    BackupAndExportManager.shareFile(
                        context,
                        summaryFile,
                        "text/plain",
                        "Monthly Summary"
                    )
                },
                onExportPdf = {
                    scope.launch {
                        val pdf = viewModel.generateMonthlyReportPdf()
                        BackupAndExportManager.shareFile(
                            context,
                            pdf,
                            "application/pdf",
                            "Monthly Report PDF"
                        )
                    }
                }
            )
        }

        ScreenRoute.MAIN_TABS -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    AppBottomBar(
                        currentTab = currentTab,
                        hasOverdueInvoices = overdueInvoicesCount > 0,
                        onSelectTab = { currentTab = it }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (currentTab) {
                        NavigationTab.HOME -> {
                            val spentMinor = overallBudget?.let { totalExpenses.minorUnits } ?: 0L
                            HomeScreen(
                                userName = userName,
                                currentMonthName = currentMonthName,
                                currency = currency,
                                totalIncome = totalIncome,
                                totalExpenses = totalExpenses,
                                netRemaining = netRemaining,
                                overallBudget = overallBudget,
                                spentBudgetMinor = spentMinor,
                                recentTransactions = transactions.take(5),
                                overdueInvoicesCount = overdueInvoicesCount,
                                insights = insights,
                                onAddExpenseClick = {
                                    activeTransactionId = null
                                    initialAddTxType = TransactionType.EXPENSE
                                    currentRoute = ScreenRoute.ADD_TRANSACTION
                                },
                                onAddIncomeClick = {
                                    activeTransactionId = null
                                    initialAddTxType = TransactionType.INCOME
                                    currentRoute = ScreenRoute.ADD_TRANSACTION
                                },
                                onAddInvoiceClick = {
                                    activeInvoiceId = null
                                    currentRoute = ScreenRoute.INVOICE_EDITOR
                                },
                                onAddBudgetClick = {
                                    currentTab = NavigationTab.BUDGET
                                },
                                onSeeAllTransactionsClick = {
                                    currentTab = NavigationTab.TRANSACTIONS
                                },
                                onTransactionClick = { txId ->
                                    activeTransactionId = txId
                                    currentRoute = ScreenRoute.TRANSACTION_DETAIL
                                },
                                onOverdueInvoicesClick = {
                                    currentTab = NavigationTab.INVOICES
                                },
                                onSettingsClick = {
                                    currentTab = NavigationTab.SETTINGS
                                }
                            )
                        }

                        NavigationTab.TRANSACTIONS -> {
                            TransactionsHistoryScreen(
                                transactions = transactions,
                                onTransactionClick = { txId ->
                                    activeTransactionId = txId
                                    currentRoute = ScreenRoute.TRANSACTION_DETAIL
                                },
                                onAddTransactionClick = {
                                    activeTransactionId = null
                                    initialAddTxType = TransactionType.EXPENSE
                                    currentRoute = ScreenRoute.ADD_TRANSACTION
                                },
                                onExportCsvClick = {
                                    scope.launch {
                                        val csv = BackupAndExportManager.exportTransactionsToCsv(context, viewModel.userId.value)
                                        BackupAndExportManager.shareFile(context, csv, "text/csv", "Export Transactions")
                                    }
                                }
                            )
                        }

                        NavigationTab.BUDGET -> {
                            BudgetScreen(
                                currentMonthName = currentMonthName,
                                currency = currency,
                                overallBudget = overallBudget,
                                overallSpentMinor = totalExpenses.minorUnits,
                                categoryBudgets = categoryBudgetsWithSpent,
                                categories = categories,
                                onAddBudget = { name, amount, catId, catName ->
                                    viewModel.saveBudget(name, amount, catId, catName)
                                },
                                onDeleteBudget = { viewModel.deleteBudget(it) },
                                onNavigateToSavingsGoals = { currentRoute = ScreenRoute.SAVINGS_GOALS },
                                onNavigateToInsights = { currentRoute = ScreenRoute.INSIGHTS },
                                onNavigateToReport = { currentRoute = ScreenRoute.MONTHLY_REPORT }
                            )
                        }

                        NavigationTab.INVOICES -> {
                            InvoicesListScreen(
                                invoices = invoices,
                                customers = customers,
                                onCreateInvoiceClick = {
                                    activeInvoiceId = null
                                    currentRoute = ScreenRoute.INVOICE_EDITOR
                                },
                                onManageCustomersClick = {
                                    currentRoute = ScreenRoute.CUSTOMERS
                                },
                                onInvoiceClick = { invId ->
                                    activeInvoiceId = invId
                                    currentRoute = ScreenRoute.INVOICE_DETAIL
                                }
                            )
                        }

                        NavigationTab.SETTINGS -> {
                            SettingsScreen(
                                userEmail = userEmail,
                                userName = userName,
                                currency = currency,
                                isAppLockEnabled = isAppLockEnabled,
                                isBiometricEnabled = isBiometricEnabledVal,
                                autoLockTimeoutSec = autoLockTimeoutSecVal,
                                themeMode = themeModeVal,
                                onSignOut = { viewModel.signOut() },
                                onNavigateToBusinessProfile = { currentRoute = ScreenRoute.BUSINESS_PROFILE },
                                onCurrencyChange = { viewModel.setCurrency(it) },
                                onToggleAppLock = {
                                    if (isAppLockEnabled) {
                                        viewModel.removeAppLock()
                                    } else {
                                        currentRoute = ScreenRoute.ONBOARDING
                                    }
                                },
                                onToggleBiometric = { viewModel.setBiometric(it) },
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onExportCsv = {
                                    scope.launch {
                                        val csv = BackupAndExportManager.exportTransactionsToCsv(context, viewModel.userId.value)
                                        BackupAndExportManager.shareFile(context, csv, "text/csv", "Export Transactions")
                                    }
                                },
                                onExportJson = {
                                    scope.launch {
                                        val json = BackupAndExportManager.exportAllDataToJson(context, viewModel.userId.value)
                                        BackupAndExportManager.shareFile(context, json, "application/json", "Export JSON")
                                    }
                                },
                                onCreateBackup = { passphrase ->
                                    scope.launch {
                                        val backup = BackupAndExportManager.createEncryptedBackup(context, viewModel.userId.value, passphrase)
                                        BackupAndExportManager.shareFile(context, backup, "application/octet-stream", "Encrypted Backup")
                                    }
                                },
                                onDeleteAllData = {
                                    viewModel.deleteAllData()
                                    currentRoute = ScreenRoute.SIGN_IN
                                },
                                onPushGoogleDrive = { passphrase, token ->
                                    scope.launch {
                                        val res = BackupAndExportManager.pushToGoogleDrive(context, viewModel.userId.value, passphrase, token)
                                        res.onSuccess {
                                            snackbarHostState.showSnackbar("Drive Sync Success: $it")
                                        }.onFailure { e ->
                                            snackbarHostState.showSnackbar("Drive Sync Failed: ${e.message}")
                                        }
                                    }
                                },
                                onRestoreGoogleDrive = { passphrase, token ->
                                    scope.launch {
                                        val res = BackupAndExportManager.restoreFromGoogleDrive(context, viewModel.userId.value, passphrase, token)
                                        res.onSuccess { count ->
                                            snackbarHostState.showSnackbar("Restored $count financial records from Google Drive!")
                                        }.onFailure { e ->
                                            snackbarHostState.showSnackbar("Restore Failed: ${e.message}")
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
