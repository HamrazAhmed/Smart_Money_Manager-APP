package com.example.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Decimal-safe representation of money stored as minor units (e.g. cents/paisa).
 * PKR 2,500.50 -> minorUnits = 250050, currency = "PKR"
 */
data class Money(
    val minorUnits: Long,
    val currency: String = "PKR"
) : Comparable<Money> {

    val fractionDigits: Int
        get() = try {
            Currency.getInstance(currency).defaultFractionDigits.coerceAtLeast(0)
        } catch (_: Exception) {
            2
        }

    operator fun plus(other: Money): Money {
        require(currency.equals(other.currency, ignoreCase = true)) {
            "Cannot add different currencies: $currency vs ${other.currency}"
        }
        return Money(minorUnits + other.minorUnits, currency)
    }

    operator fun minus(other: Money): Money {
        require(currency.equals(other.currency, ignoreCase = true)) {
            "Cannot subtract different currencies: $currency vs ${other.currency}"
        }
        return Money(minorUnits - other.minorUnits, currency)
    }

    /**
     * Multiply money by quantity in thousandths (e.g. 1.500 -> 1500L).
     */
    fun timesQuantityMilli(quantityMilli: Long): Money {
        val qty = BigDecimal.valueOf(quantityMilli).divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP)
        val result = BigDecimal.valueOf(minorUnits).multiply(qty).setScale(0, RoundingMode.HALF_UP)
        return Money(result.longValueExact(), currency)
    }

    /**
     * Compute percentage using basis points (100 bps = 1.00%, 1500 bps = 15.00%).
     */
    fun percent(bps: Int): Money {
        if (bps == 0 || minorUnits == 0L) return Money(0L, currency)
        val result = BigDecimal.valueOf(minorUnits)
            .multiply(BigDecimal.valueOf(bps.toLong()))
            .divide(BigDecimal.valueOf(10000), 0, RoundingMode.HALF_UP)
        return Money(result.longValueExact(), currency)
    }

    fun toBigDecimal(): BigDecimal {
        val divisor = BigDecimal.TEN.pow(fractionDigits)
        return BigDecimal.valueOf(minorUnits).divide(divisor, fractionDigits, RoundingMode.HALF_UP)
    }

    /**
     * Formats amount according to currency and locale.
     * E.g. "PKR 120,000" or "PKR 2,500.50"
     */
    fun format(includeCurrency: Boolean = true, forceDecimals: Boolean = false): String {
        val bd = toBigDecimal()
        val format = NumberFormat.getNumberInstance(Locale.getDefault())
        if (!forceDecimals && minorUnits % 100L == 0L && fractionDigits == 2) {
            format.minimumFractionDigits = 0
            format.maximumFractionDigits = 0
        } else {
            format.minimumFractionDigits = fractionDigits
            format.maximumFractionDigits = fractionDigits
        }
        val formattedNumber = format.format(bd)
        return if (includeCurrency) "$currency $formattedNumber" else formattedNumber
    }

    override fun compareTo(other: Money): Int {
        require(currency.equals(other.currency, ignoreCase = true)) {
            "Cannot compare different currencies: $currency vs ${other.currency}"
        }
        return minorUnits.compareTo(other.minorUnits)
    }

    companion object {
        fun zero(currency: String = "PKR"): Money = Money(0L, currency)

        fun fromMajorUnits(amount: Double, currency: String = "PKR"): Money {
            val bd = BigDecimal.valueOf(amount)
            val digits = try {
                Currency.getInstance(currency).defaultFractionDigits.coerceAtLeast(0)
            } catch (_: Exception) {
                2
            }
            val multiplier = BigDecimal.TEN.pow(digits)
            val minor = bd.multiply(multiplier).setScale(0, RoundingMode.HALF_UP).longValueExact()
            return Money(minor, currency)
        }

        fun parseString(text: String, currency: String = "PKR"): Money? {
            val clean = text.trim().replace(",", "").replace(" ", "")
            if (clean.isEmpty()) return null
            return try {
                val bd = BigDecimal(clean)
                val digits = try {
                    Currency.getInstance(currency).defaultFractionDigits.coerceAtLeast(0)
                } catch (_: Exception) {
                    2
                }
                val multiplier = BigDecimal.TEN.pow(digits)
                val minor = bd.multiply(multiplier).setScale(0, RoundingMode.HALF_UP).longValueExact()
                Money(minor, currency)
            } catch (_: Exception) {
                null
            }
        }
    }
}
