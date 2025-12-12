package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY dateEpochDay DESC, createdAt DESC")
    fun getAllTransactions(userId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay DESC, createdAt DESC")
    fun getTransactionsBetween(userId: String, startDay: Long, endDay: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY dateEpochDay DESC, createdAt DESC LIMIT :limit")
    fun getRecentTransactions(userId: String, limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE transactionId = :id")
    suspend fun getTransactionById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE transactionId = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM transactions WHERE userId = :userId")
    suspend fun deleteAll(userId: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE userId = :userId AND isHidden = 0 ORDER BY name ASC")
    fun getCategories(userId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE userId = :userId AND type = :type AND isHidden = 0 ORDER BY name ASC")
    fun getCategoriesByType(userId: String, type: TransactionType): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE categoryId = :id")
    suspend fun delete(id: String)

    @Query("SELECT COUNT(*) FROM categories WHERE userId = :userId")
    suspend fun count(userId: String): Int
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE userId = :userId ORDER BY name ASC")
    fun getBudgets(userId: String): Flow<List<BudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE budgetId = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM budgets WHERE userId = :userId")
    suspend fun deleteAll(userId: String)
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals WHERE userId = :userId ORDER BY createdAt DESC")
    fun getGoals(userId: String): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE goalId = :goalId")
    suspend fun getGoal(goalId: String): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoalEntity)

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE goalId = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM savings_contributions WHERE goalId = :goalId ORDER BY dateEpochDay DESC")
    fun getContributions(goalId: String): Flow<List<SavingsContributionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContribution(contribution: SavingsContributionEntity)

    @Query("DELETE FROM savings_contributions WHERE contributionId = :id")
    suspend fun deleteContribution(id: String)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE userId = :userId AND isArchived = 0 ORDER BY name ASC")
    fun getCustomers(userId: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE customerId = :id")
    suspend fun getCustomerById(id: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Query("UPDATE customers SET isArchived = 1 WHERE customerId = :id")
    suspend fun archive(id: String)

    @Query("DELETE FROM customers WHERE customerId = :id")
    suspend fun delete(id: String)
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices WHERE userId = :userId ORDER BY invoiceDateEpochDay DESC, createdAt DESC")
    fun getInvoices(userId: String): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE invoiceId = :id")
    suspend fun getInvoiceById(id: String): InvoiceEntity?

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY position ASC")
    fun getInvoiceItems(invoiceId: String): Flow<List<InvoiceItemEntity>>

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY position ASC")
    suspend fun getInvoiceItemsSync(invoiceId: String): List<InvoiceItemEntity>

    @Query("SELECT * FROM invoice_payments WHERE invoiceId = :invoiceId ORDER BY dateEpochDay DESC")
    fun getInvoicePayments(invoiceId: String): Flow<List<InvoicePaymentEntity>>

    @Query("SELECT * FROM invoice_payments WHERE invoiceId = :invoiceId ORDER BY dateEpochDay DESC")
    suspend fun getInvoicePaymentsSync(invoiceId: String): List<InvoicePaymentEntity>

    @Query("SELECT COUNT(*) > 0 FROM invoices WHERE userId = :userId AND invoiceNumber = :number")
    suspend fun existsNumber(userId: String, number: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity)

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Query("DELETE FROM invoices WHERE invoiceId = :id")
    suspend fun deleteInvoice(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsForInvoice(invoiceId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: InvoicePaymentEntity)

    @Query("DELETE FROM invoice_payments WHERE paymentId = :paymentId")
    suspend fun deletePayment(paymentId: String)
}

@Dao
interface BusinessProfileDao {
    @Query("SELECT * FROM business_profile WHERE userId = :userId")
    fun getProfile(userId: String): Flow<BusinessProfileEntity?>

    @Query("SELECT * FROM business_profile WHERE userId = :userId")
    suspend fun getProfileSync(userId: String): BusinessProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(profile: BusinessProfileEntity)
}

@Dao
interface InvoiceSettingsDao {
    @Query("SELECT * FROM invoice_settings WHERE userId = :userId")
    fun getSettings(userId: String): Flow<InvoiceSettingsEntity?>

    @Query("SELECT * FROM invoice_settings WHERE userId = :userId")
    suspend fun getSettingsSync(userId: String): InvoiceSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(settings: InvoiceSettingsEntity)
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_rules WHERE userId = :userId AND isPaused = 0")
    fun getActiveRules(userId: String): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules WHERE userId = :userId")
    fun getAllRules(userId: String): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules WHERE userId = :userId AND isPaused = 0")
    suspend fun getActiveRulesSync(userId: String): List<RecurringRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: RecurringRuleEntity)

    @Update
    suspend fun update(rule: RecurringRuleEntity)

    @Query("DELETE FROM recurring_rules WHERE ruleId = :ruleId")
    suspend fun delete(ruleId: String)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE userId = :userId")
    suspend fun getUser(userId: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(user: UserEntity)
}
