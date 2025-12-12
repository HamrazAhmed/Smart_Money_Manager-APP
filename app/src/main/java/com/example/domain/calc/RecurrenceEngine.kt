package com.example.domain.calc

import com.example.data.db.AppDatabase
import com.example.data.db.TransactionEntity
import com.example.domain.model.Frequency
import java.time.LocalDate
import java.util.UUID

object RecurrenceEngine {

    /**
     * Reconciles recurring transactions up to today.
     * Inserts any missed occurrences idempotently.
     */
    suspend fun runCatchUp(db: AppDatabase, userId: String) {
        val todayEpochDay = LocalDate.now().toEpochDay()
        val rules = db.recurringDao().getActiveRulesSync(userId)

        for (rule in rules) {
            var currentDueDay = rule.nextDueDateEpochDay
            var generatedCount = 0

            while (currentDueDay <= todayEpochDay) {
                // If past end date, break
                if (rule.endDateEpochDay != null && currentDueDay > rule.endDateEpochDay) {
                    break
                }

                val transaction = TransactionEntity(
                    transactionId = UUID.randomUUID().toString(),
                    userId = userId,
                    type = rule.type,
                    amountMinor = rule.amountMinor,
                    currency = rule.currency,
                    categoryId = rule.categoryId,
                    description = rule.description,
                    dateEpochDay = currentDueDay,
                    paymentMethod = rule.paymentMethod,
                    recurringRuleId = rule.ruleId,
                    occurrenceDateEpochDay = currentDueDay,
                    note = "Recurring payment"
                )

                // insertIgnore uses UNIQUE index on (recurringRuleId, occurrenceDateEpochDay)
                db.transactionDao().insertIgnore(transaction)
                generatedCount++

                // Advance to next due date
                val curDate = LocalDate.ofEpochDay(currentDueDay)
                val nextDate = when (rule.frequency) {
                    Frequency.DAILY -> curDate.plusDays(1)
                    Frequency.WEEKLY -> curDate.plusWeeks(1)
                    Frequency.MONTHLY -> curDate.plusMonths(1)
                    Frequency.YEARLY -> curDate.plusYears(1)
                }
                currentDueDay = nextDate.toEpochDay()
            }

            if (generatedCount > 0) {
                db.recurringDao().update(
                    rule.copy(
                        nextDueDateEpochDay = currentDueDay,
                        lastGeneratedDateEpochDay = todayEpochDay
                    )
                )
            }
        }
    }
}
