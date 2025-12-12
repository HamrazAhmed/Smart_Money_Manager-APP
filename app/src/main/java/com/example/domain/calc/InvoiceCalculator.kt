package com.example.domain.calc

import com.example.domain.model.InvoiceItem
import com.example.domain.model.Money
import java.math.BigDecimal
import java.math.RoundingMode

data class LineCalculationResult(
    val gross: Money,
    val discount: Money,
    val taxable: Money,
    val tax: Money,
    val total: Money,
    val taxName: String
)

data class InvoiceTotalsResult(
    val lines: List<LineCalculationResult>,
    val subtotal: Money,
    val discountTotal: Money,
    val taxableTotal: Money,
    val taxByName: Map<String, Money>,
    val taxTotal: Money,
    val total: Money
)

object InvoiceCalculator {

    fun calculateLine(item: InvoiceItem, currency: String): LineCalculationResult {
        // quantity in thousandths: 1000L = 1.000
        val qty = BigDecimal.valueOf(item.quantityMilli)
            .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP)
        val unitPrice = BigDecimal.valueOf(item.unitPriceMinor)
        val grossMinor = qty.multiply(unitPrice).setScale(0, RoundingMode.HALF_UP).longValueExact()
        val gross = Money(grossMinor, currency)

        val discountMinor = if (item.discountFixedMinor > 0L) {
            item.discountFixedMinor.coerceAtMost(grossMinor)
        } else if (item.discountBps > 0) {
            BigDecimal.valueOf(grossMinor)
                .multiply(BigDecimal.valueOf(item.discountBps.toLong()))
                .divide(BigDecimal.valueOf(10000), 0, RoundingMode.HALF_UP)
                .longValueExact()
                .coerceAtMost(grossMinor)
        } else {
            0L
        }
        val discount = Money(discountMinor, currency)

        val taxableMinor = (grossMinor - discountMinor).coerceAtLeast(0L)
        val taxable = Money(taxableMinor, currency)

        val taxMinor = if (item.taxBps > 0) {
            BigDecimal.valueOf(taxableMinor)
                .multiply(BigDecimal.valueOf(item.taxBps.toLong()))
                .divide(BigDecimal.valueOf(10000), 0, RoundingMode.HALF_UP)
                .longValueExact()
        } else {
            0L
        }
        val tax = Money(taxMinor, currency)

        val total = taxable + tax
        return LineCalculationResult(
            gross = gross,
            discount = discount,
            taxable = taxable,
            tax = tax,
            total = total,
            taxName = item.taxName
        )
    }

    fun calculate(items: List<InvoiceItem>, currency: String): InvoiceTotalsResult {
        val lines = items.map { calculateLine(it, currency) }
        var subtotalMinor = 0L
        var discountMinor = 0L
        var taxableMinor = 0L
        var taxTotalMinor = 0L
        val taxGroups = mutableMapOf<String, Long>()

        for (line in lines) {
            subtotalMinor += line.gross.minorUnits
            discountMinor += line.discount.minorUnits
            taxableMinor += line.taxable.minorUnits
            taxTotalMinor += line.tax.minorUnits

            if (line.tax.minorUnits > 0L) {
                val current = taxGroups.getOrDefault(line.taxName, 0L)
                taxGroups[line.taxName] = current + line.tax.minorUnits
            }
        }

        val totalMinor = (taxableMinor + taxTotalMinor).coerceAtLeast(0L)
        val taxByName = taxGroups.mapValues { Money(it.value, currency) }

        return InvoiceTotalsResult(
            lines = lines,
            subtotal = Money(subtotalMinor, currency),
            discountTotal = Money(discountMinor, currency),
            taxableTotal = Money(taxableMinor, currency),
            taxByName = taxByName,
            taxTotal = Money(taxTotalMinor, currency),
            total = Money(totalMinor, currency)
        )
    }
}
