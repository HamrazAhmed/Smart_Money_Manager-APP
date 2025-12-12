package com.example.domain.model

enum class TransactionType {
    EXPENSE,
    INCOME
}

data class Transaction(
    val transactionId: String,
    val userId: String,
    val type: TransactionType,
    val amountMinor: Long,
    val currency: String,
    val categoryId: String,
    val categoryName: String = "",
    val categoryIcon: String = "category",
    val description: String,
    val dateEpochDay: Long,
    val paymentMethod: String,
    val note: String = "",
    val receiptUri: String? = null,
    val recurringRuleId: String? = null,
    val occurrenceDateEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val money: Money get() = Money(amountMinor, currency)
}

data class Category(
    val categoryId: String,
    val userId: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val isDefault: Boolean = false,
    val isHidden: Boolean = false
)

data class Budget(
    val budgetId: String,
    val userId: String,
    val name: String,
    val amountMinor: Long,
    val currency: String = "PKR",
    val categoryId: String? = null, // null means overall budget
    val categoryName: String? = null,
    val startDateEpochDay: Long,
    val alertThresholdPct: Int = 75
) {
    val money: Money get() = Money(amountMinor, currency)
}

data class SavingsGoal(
    val goalId: String,
    val userId: String,
    val name: String,
    val targetMinor: Long,
    val currentMinor: Long,
    val currency: String = "PKR",
    val targetDateEpochDay: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val targetMoney: Money get() = Money(targetMinor, currency)
    val currentMoney: Money get() = Money(currentMinor, currency)
    val progressPct: Int get() = if (targetMinor > 0) ((currentMinor.toDouble() / targetMinor) * 100).toInt().coerceAtMost(100) else 0
}

data class SavingsContribution(
    val contributionId: String,
    val goalId: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = ""
)

enum class InvoiceStatus {
    DRAFT,
    SENT,
    PARTIALLY_PAID,
    PAID,
    CANCELLED
}

enum class DisplayStatus {
    DRAFT,
    SENT,
    PARTIALLY_PAID,
    PAID,
    OVERDUE,
    CANCELLED
}

enum class InvoiceTemplate {
    CLEAN,
    MODERN,
    BUSINESS
}

data class Invoice(
    val invoiceId: String,
    val userId: String,
    val customerId: String,
    val invoiceNumber: String,
    val invoiceDateEpochDay: Long,
    val dueDateEpochDay: Long,
    val currency: String,
    val status: InvoiceStatus,
    val subtotalMinor: Long,
    val discountMinor: Long,
    val taxMinor: Long,
    val totalMinor: Long,
    val amountPaidMinor: Long = 0L,
    val notes: String = "",
    val paymentInstructions: String = "",
    val template: InvoiceTemplate = InvoiceTemplate.CLEAN,
    val customerSnapshotJson: String = "",
    val businessSnapshotJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalMoney: Money get() = Money(totalMinor, currency)
    val amountPaidMoney: Money get() = Money(amountPaidMinor, currency)
    val balanceDueMoney: Money get() = Money((totalMinor - amountPaidMinor).coerceAtLeast(0L), currency)

    fun getDisplayStatus(todayEpochDay: Long): DisplayStatus {
        return if (status in setOf(InvoiceStatus.SENT, InvoiceStatus.PARTIALLY_PAID) && dueDateEpochDay < todayEpochDay) {
            DisplayStatus.OVERDUE
        } else {
            when (status) {
                InvoiceStatus.DRAFT -> DisplayStatus.DRAFT
                InvoiceStatus.SENT -> DisplayStatus.SENT
                InvoiceStatus.PARTIALLY_PAID -> DisplayStatus.PARTIALLY_PAID
                InvoiceStatus.PAID -> DisplayStatus.PAID
                InvoiceStatus.CANCELLED -> DisplayStatus.CANCELLED
            }
        }
    }
}

data class InvoiceItem(
    val itemId: String,
    val invoiceId: String,
    val position: Int,
    val description: String,
    val quantityMilli: Long, // thousandths, e.g. 1.0 -> 1000L
    val unitPriceMinor: Long,
    val discountBps: Int = 0, // basis points, e.g. 500 = 5%
    val discountFixedMinor: Long = 0L,
    val taxName: String = "Tax",
    val taxBps: Int = 0, // basis points, e.g. 1500 = 15%
    val lineTotalMinor: Long = 0L
)

data class InvoicePayment(
    val paymentId: String,
    val invoiceId: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = ""
)

data class Customer(
    val customerId: String,
    val userId: String,
    val name: String,
    val company: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class BusinessProfile(
    val userId: String,
    val businessName: String,
    val ownerName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val website: String = "",
    val taxNumber: String = "",
    val logoUri: String? = null,
    val defaultCurrency: String = "PKR",
    val paymentInstructions: String = "",
    val accentColor: Long = 0xFF0F4C81L
)

data class InvoiceSettings(
    val userId: String,
    val prefix: String = "INV-",
    val nextNumber: Int = 1,
    val padding: Int = 4,
    val defaultTaxName: String = "VAT",
    val defaultTaxBps: Int = 0,
    val defaultTemplate: InvoiceTemplate = InvoiceTemplate.CLEAN,
    val defaultPaymentTermDays: Int = 14,
    val defaultNotes: String = "Thank you for your business!"
) {
    fun formatNextNumber(number: Int = nextNumber): String {
        return "$prefix${number.toString().padStart(padding, '0')}"
    }
}

enum class Frequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY
}

data class RecurringRule(
    val ruleId: String,
    val userId: String,
    val type: TransactionType,
    val amountMinor: Long,
    val currency: String,
    val categoryId: String,
    val description: String,
    val paymentMethod: String,
    val frequency: Frequency,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val nextDueDateEpochDay: Long,
    val lastGeneratedDateEpochDay: Long? = null,
    val isPaused: Boolean = false
)

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    data class Validation(val field: String, val message: String) : AppError
    data object DuplicateInvoiceNumber : AppError
    data class Storage(val message: String) : AppError
    data class Pdf(val message: String) : AppError
    data class Backup(val message: String) : AppError
    data class Network(val message: String) : AppError
    data class Auth(val message: String) : AppError
    data class Unknown(val message: String) : AppError
}
