package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.model.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        PaymentMethodEntity::class,
        TransactionEntity::class,
        RecurringRuleEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        SavingsContributionEntity::class,
        CustomerEntity::class,
        BusinessProfileEntity::class,
        InvoiceSettingsEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        InvoicePaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun customerDao(): CustomerDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun businessProfileDao(): BusinessProfileDao
    abstract fun invoiceSettingsDao(): InvoiceSettingsDao
    abstract fun recurringDao(): RecurringDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context, userId: String = "local_user"): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_money_manager.db"
                )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed default categories
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultData(getInstance(context, userId), userId)
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedDefaultData(db: AppDatabase, userId: String) {
            val defaultExpenseCategories = listOf(
                "Food" to "restaurant",
                "Transport" to "directions_bus",
                "Shopping" to "shopping_bag",
                "Bills" to "receipt_long",
                "Education" to "school",
                "Health" to "medical_services",
                "Entertainment" to "movie",
                "Rent" to "home",
                "Subscriptions" to "subscriptions",
                "Travel" to "flight",
                "Personal" to "person",
                "Other" to "more_horiz"
            ).map { (name, icon) ->
                CategoryEntity(
                    categoryId = UUID.randomUUID().toString(),
                    userId = userId,
                    name = name,
                    type = TransactionType.EXPENSE,
                    iconKey = icon,
                    isDefault = true
                )
            }

            val defaultIncomeCategories = listOf(
                "Salary" to "payments",
                "Freelance" to "work",
                "Business" to "storefront",
                "Gift" to "redeem",
                "Investment" to "trending_up",
                "Other" to "attach_money"
            ).map { (name, icon) ->
                CategoryEntity(
                    categoryId = UUID.randomUUID().toString(),
                    userId = userId,
                    name = name,
                    type = TransactionType.INCOME,
                    iconKey = icon,
                    isDefault = true
                )
            }

            db.categoryDao().insertAll(defaultExpenseCategories + defaultIncomeCategories)

            // Seed default invoice settings
            db.invoiceSettingsDao().insertOrUpdate(
                InvoiceSettingsEntity(
                    userId = userId,
                    prefix = "INV-",
                    nextNumber = 1,
                    padding = 4,
                    defaultTaxName = "VAT",
                    defaultTaxBps = 0,
                    defaultPaymentTermDays = 14
                )
            )

            // Seed default business profile
            db.businessProfileDao().insertOrUpdate(
                BusinessProfileEntity(
                    userId = userId,
                    businessName = "My Business",
                    ownerName = "Owner",
                    defaultCurrency = "PKR"
                )
            )
        }
    }
}
