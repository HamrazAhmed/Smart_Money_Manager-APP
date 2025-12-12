package com.example.domain.ai

import com.example.domain.model.Money

object SmartAiAssist {

    /**
     * Offline smart category suggestions based on user description.
     */
    fun suggestCategory(description: String, availableCategories: List<String>): String? {
        val lower = description.lowercase().trim()
        if (lower.isEmpty()) return null

        val keywordMap = mapOf(
            "Food" to listOf("dinner", "lunch", "breakfast", "burger", "pizza", "restaurant", "cafe", "coffee", "grocery", "groceries", "supermarket", "snacks", "tea", "kfc", "mcdonalds", "subway", "food", "eat"),
            "Transport" to listOf("uber", "careem", "taxi", "bus", "train", "metro", "fuel", "petrol", "diesel", "gas", "parking", "toll", "flight", "ticket", "airline", "commute", "car"),
            "Bills" to listOf("electricity", "electric", "power", "water", "gas bill", "utility", "internet", "wifi", "broadband", "mobile bill", "recharge", "phone bill"),
            "Shopping" to listOf("amazon", "daraz", "clothes", "shoes", "shirt", "mall", "electronics", "gadget", "watch", "store", "purchase", "shopping"),
            "Entertainment" to listOf("movie", "cinema", "netflix", "spotify", "games", "steam", "playstation", "xbox", "concert", "outing", "party"),
            "Health" to listOf("pharmacy", "medicine", "doctor", "clinic", "hospital", "dentist", "medical", "checkup", "vitamins", "prescription"),
            "Education" to listOf("tuition", "course", "udemy", "books", "school", "college", "university", "fee", "exam", "academy"),
            "Rent" to listOf("rent", "house rent", "apartment", "hostel", "office rent"),
            "Subscriptions" to listOf("subscription", "youtube premium", "icloud", "google drive", "chatgpt", "software", "licence"),
            "Personal" to listOf("haircut", "salon", "barber", "grooming", "gym", "fitness", "spa"),
            "Salary" to listOf("salary", "paycheck", "wages", "payroll", "monthly pay"),
            "Freelance" to listOf("freelance", "upwork", "fiverr", "contract", "client payment", "project fee", "design fee"),
            "Investment" to listOf("dividend", "stocks", "profit", "interest", "crypto gain", "shares", "return")
        )

        for ((category, keywords) in keywordMap) {
            for (kw in keywords) {
                if (lower.contains(kw)) {
                    // Match with available categories if exists
                    val matched = availableCategories.find { it.equals(category, ignoreCase = true) }
                    return matched ?: category
                }
            }
        }
        return null
    }

    /**
     * AI payment reminder generator with multiple tones (PRD §42).
     */
    enum class ReminderTone {
        PROFESSIONAL,
        FRIENDLY,
        SHORT
    }

    fun generatePaymentReminder(
        invoiceNumber: String,
        customerName: String,
        dueDateFormatted: String,
        balanceDue: Money,
        businessName: String,
        tone: ReminderTone
    ): String {
        val amount = balanceDue.format()
        return when (tone) {
            ReminderTone.PROFESSIONAL -> """
                Dear $customerName,
                
                This is a formal reminder regarding invoice $invoiceNumber for $amount from $businessName, which was due on $dueDateFormatted.
                
                Could you please review and confirm the status of this payment at your earliest convenience? The payment details are provided on the invoice.
                
                Thank you for your prompt attention.
                
                Best regards,
                $businessName
            """.trimIndent()

            ReminderTone.FRIENDLY -> """
                Hi $customerName!
                
                Hope you're having a great week. Just a quick and friendly reminder about invoice $invoiceNumber ($amount) for $businessName, which was due on $dueDateFormatted.
                
                Let us know if you need any assistance or another copy of the invoice. Thank you!
                
                Warm regards,
                $businessName
            """.trimIndent()

            ReminderTone.SHORT -> """
                Reminder: Invoice $invoiceNumber ($amount) for $businessName is due on $dueDateFormatted. Please submit the balance at your earliest convenience. Thank you!
            """.trimIndent()
        }
    }

    /**
     * Invoice item wording suggestion.
     */
    fun suggestInvoiceItemWording(input: String): Pair<String, String> {
        val clean = input.trim()
        val lower = clean.lowercase()
        return when {
            lower.contains("web") || lower.contains("site") ->
                "Website Design & Development" to "Responsive multi-page website design, UI styling, and production deployment."
            lower.contains("logo") || lower.contains("brand") ->
                "Brand Identity & Logo Design" to "Custom logo concepts, vector source files, and brand style guide."
            lower.contains("app") || lower.contains("mobile") ->
                "Mobile Application Development" to "Native mobile app engineering, UI screens, and API integration."
            lower.contains("consult") || lower.contains("advis") ->
                "Professional Consulting Services" to "Strategic business advisory, planning, and technical consultation."
            lower.contains("seo") || lower.contains("market") ->
                "Digital Marketing & SEO Optimization" to "Search ranking audit, keyword strategy, and campaign setup."
            lower.contains("tutor") || lower.contains("teach") ->
                "Tutoring & Training Sessions" to "Personalized academic coaching and subject coursework reviews."
            else ->
                clean.ifBlank { "Professional Service" } to "Deliverables and services completed according to client brief."
        }
    }

    /**
     * Rule-based spending insights generated purely from actual numbers (TRD §5.7).
     */
    fun generateDeterministicInsights(
        incomeTotal: Money,
        expenseTotal: Money,
        categoryTotals: List<Pair<String, Long>>,
        budgetRemaining: Money?,
        totalCount: Int
    ): List<String> {
        if (totalCount < 2) {
            return listOf("Add more transactions to unlock spending insights.")
        }
        val insights = mutableListOf<String>()

        val sorted = categoryTotals.sortedByDescending { it.second }
        if (sorted.isNotEmpty() && sorted.first().second > 0L) {
            val topCategory = sorted.first()
            val topMoney = Money(topCategory.second, expenseTotal.currency)
            val pct = if (expenseTotal.minorUnits > 0L) {
                ((topCategory.second.toDouble() / expenseTotal.minorUnits) * 100).toInt()
            } else 0
            insights.add("${topCategory.first} is your largest expense category this month (${topMoney.format()} · $pct% of total).")
        }

        if (incomeTotal.minorUnits > 0L && expenseTotal.minorUnits > 0L) {
            val savingsRate = (((incomeTotal.minorUnits - expenseTotal.minorUnits).toDouble() / incomeTotal.minorUnits) * 100).toInt()
            if (savingsRate > 0) {
                insights.add("You are saving approximately $savingsRate% of your income this month.")
            } else if (savingsRate < 0) {
                insights.add("Your expenses currently exceed your income this month by ${(expenseTotal - incomeTotal).format()}.")
            }
        }

        if (budgetRemaining != null) {
            if (budgetRemaining.minorUnits < 0L) {
                insights.add("You are above this month's planned overall budget limit.")
            } else {
                insights.add("You have ${budgetRemaining.format()} remaining in your planned budget.")
            }
        }

        if (insights.isEmpty()) {
            insights.add("Add more transactions to unlock spending insights.")
        }
        return insights
    }
}
