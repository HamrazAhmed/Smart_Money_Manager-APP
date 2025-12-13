package com.example

import com.example.domain.calc.InvoiceCalculator
import com.example.domain.model.InvoiceItem
import com.example.domain.model.Money
import com.example.security.PinManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ExampleUnitTest {

    @Test
    fun money_arithmetic_isAccurate() {
        // PKR 120,000.50 -> 12000050 minor units
        val m1 = Money(12000050L, "PKR")
        // PKR 5,000.25 -> 500025 minor units
        val m2 = Money(500025L, "PKR")

        val sum = m1 + m2
        assertEquals(12500075L, sum.minorUnits)

        val diff = m1 - m2
        assertEquals(11500025L, diff.minorUnits)

        // Scaling by quantity in thousandths: 2.5 items -> 2500L
        // Unit price = PKR 10.00 -> 1000L
        val unitPrice = Money(1000L, "PKR")
        val total = unitPrice.timesQuantityMilli(2500L)
        assertEquals(2500L, total.minorUnits) // PKR 25.00

        // Percent: 15% of PKR 200.00 (20000 minor)
        val p = Money(20000L, "PKR").percent(1500) // 1500 bps = 15.00%
        assertEquals(3000L, p.minorUnits) // PKR 30.00
    }

    @Test
    fun invoiceCalculator_goldenTests() {
        val items = listOf(
            // Item 1: 2 units at PKR 50.00 (5000L), 10% discount (1000 bps), 5% tax (500 bps)
            // Gross = 2 * 50.00 = 100.00 (10000L)
            // Discount = 10% of 100 = 10.00 (1000L)
            // Taxable = 90.00 (9000L)
            // Tax = 5% of 90.00 = 4.50 (450L)
            // Line total = 94.50 (9450L)
            InvoiceItem(
                itemId = UUID.randomUUID().toString(),
                invoiceId = "inv-1",
                position = 0,
                description = "Design Services",
                quantityMilli = 2000L,
                unitPriceMinor = 5000L,
                discountBps = 1000,
                taxBps = 500,
                taxName = "VAT"
            ),
            // Item 2: 1 unit at PKR 200.00 (20000L), no discount, 15% tax (1500 bps)
            // Gross = 200.00 (20000L)
            // Tax = 15% of 200 = 30.00 (3000L)
            // Line total = 230.00 (23000L)
            InvoiceItem(
                itemId = UUID.randomUUID().toString(),
                invoiceId = "inv-1",
                position = 1,
                description = "Hosting",
                quantityMilli = 1000L,
                unitPriceMinor = 20000L,
                discountBps = 0,
                taxBps = 1500,
                taxName = "GST"
            )
        )

        val result = InvoiceCalculator.calculate(items, "PKR")

        // Subtotal = 100.00 + 200.00 = 300.00 (30000L)
        assertEquals(30000L, result.subtotal.minorUnits)
        // Discount total = 10.00 (1000L)
        assertEquals(1000L, result.discountTotal.minorUnits)
        // Taxable total = 90.00 + 200.00 = 290.00 (29000L)
        assertEquals(29000L, result.taxableTotal.minorUnits)
        // Tax total = 4.50 + 30.00 = 34.50 (3450L)
        assertEquals(3450L, result.taxTotal.minorUnits)
        // Total = 290.00 + 34.50 = 324.50 (32450L)
        assertEquals(32450L, result.total.minorUnits)
    }

    @Test
    fun pinManager_hashAndVerify() {
        val pin = "1234"
        val salt = PinManager.generateSalt()
        val hash = PinManager.hashPin(pin, salt)

        assertTrue(PinManager.verifyPin("1234", hash, salt))
        assertFalse(PinManager.verifyPin("9999", hash, salt))
    }
}
