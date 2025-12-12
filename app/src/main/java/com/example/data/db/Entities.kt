package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.Frequency
import com.example.domain.model.InvoiceStatus
import com.example.domain.model.InvoiceTemplate
import com.example.domain.model.TransactionType

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val userId: String,
    val googleSub: String? = null,
    val email: String = "",
    val displayName: String = "",
    val currency: String = "PKR",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val categoryId: String,
    val userId: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val isDefault: Boolean = false,
    val isHidden: Boolean = false
)

@Entity(tableName = "payment_methods")
data class PaymentMethodEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["userId", "dateEpochDay"]),
        Index(value = ["userId", "categoryId", "dateEpochDay"]),
        Index(value = ["recurringRuleId", "occurrenceDateEpochDay"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey val transactionId: String,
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
)

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
    @PrimaryKey val ruleId: String,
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

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val budgetId: String,
    val userId: String,
    val name: String,
    val amountMinor: Long,
    val currency: String = "PKR",
    val categoryId: String? = null,
    val categoryName: String? = null,
    val startDateEpochDay: Long,
    val alertThresholdPct: Int = 75
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val goalId: String,
    val userId: String,
    val name: String,
    val targetMinor: Long,
    val currentMinor: Long,
    val currency: String = "PKR",
    val targetDateEpochDay: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "savings_contributions")
data class SavingsContributionEntity(
    @PrimaryKey val contributionId: String,
    val goalId: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = ""
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val customerId: String,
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

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val userId: String,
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

@Entity(tableName = "invoice_settings")
data class InvoiceSettingsEntity(
    @PrimaryKey val userId: String,
    val prefix: String = "INV-",
    val nextNumber: Int = 1,
    val padding: Int = 4,
    val defaultTaxName: String = "VAT",
    val defaultTaxBps: Int = 0,
    val defaultTemplate: InvoiceTemplate = InvoiceTemplate.CLEAN,
    val defaultPaymentTermDays: Int = 14,
    val defaultNotes: String = "Thank you for your business!"
) {
    fun formatNextNumber(number: Int = nextNumber): String = "$prefix${number.toString().padStart(padding, '0')}"
}

@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["userId", "invoiceNumber"], unique = true),
        Index(value = ["userId", "status"]),
        Index(value = ["userId", "dueDateEpochDay"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey val invoiceId: String,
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
)

@Entity(tableName = "invoice_items")
data class InvoiceItemEntity(
    @PrimaryKey val itemId: String,
    val invoiceId: String,
    val position: Int,
    val description: String,
    val quantityMilli: Long,
    val unitPriceMinor: Long,
    val discountBps: Int = 0,
    val discountFixedMinor: Long = 0L,
    val taxName: String = "Tax",
    val taxBps: Int = 0,
    val lineTotalMinor: Long = 0L
)

@Entity(tableName = "invoice_payments")
data class InvoicePaymentEntity(
    @PrimaryKey val paymentId: String,
    val invoiceId: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = ""
)
