package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.domain.calc.InvoiceCalculator
import com.example.domain.model.BusinessProfile
import com.example.domain.model.Customer
import com.example.domain.model.Invoice
import com.example.domain.model.InvoiceItem
import com.example.domain.model.InvoiceTemplate
import com.example.domain.model.Money
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object InvoicePdfEngine {

    const val PAGE_WIDTH = 595 // A4 width in points
    const val PAGE_HEIGHT = 842 // A4 height in points
    const val MARGIN = 40f

    /**
     * Generates a deterministic PDF file for the given invoice.
     * Returns the generated File in app cache.
     */
    fun generateInvoicePdf(
        context: Context,
        invoice: Invoice,
        items: List<InvoiceItem>,
        customer: Customer?,
        businessProfile: BusinessProfile?
    ): File {
        val pdfDocument = PdfDocument()
        val totals = InvoiceCalculator.calculate(items, invoice.currency)

        val outputDir = File(context.cacheDir, "shared_pdfs")
        if (!outputDir.exists()) outputDir.mkdirs()
        val outputFile = File(outputDir, "${invoice.invoiceNumber}.pdf")

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFakeBoldText = true }

        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val invoiceDateStr = dateFormat.format(Date(invoice.invoiceDateEpochDay * 86400000L))
        val dueDateStr = dateFormat.format(Date(invoice.dueDateEpochDay * 86400000L))

        val accentColorInt = when (invoice.template) {
            InvoiceTemplate.CLEAN -> 0xFF0F4C81.toInt()
            InvoiceTemplate.MODERN -> 0xFF173F68.toInt()
            InvoiceTemplate.BUSINESS -> 0xFF14191F.toInt()
        }

        // We paginate items: approx 16 items per page
        val itemsPerPage = 16
        val pagesCount = ((items.size + itemsPerPage - 1) / itemsPerPage).coerceAtLeast(1)

        for (pageIndex in 0 until pagesCount) {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var y = MARGIN

            // 1. Draw Template Header
            when (invoice.template) {
                InvoiceTemplate.MODERN -> {
                    // Accent colored banner
                    paint.color = accentColorInt
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 110f, paint)

                    // Business Name & Title inside banner
                    titlePaint.color = Color.WHITE
                    titlePaint.textSize = 20f
                    canvas.drawText(businessProfile?.businessName ?: "My Business", MARGIN, 45f, titlePaint)

                    paint.color = Color.WHITE
                    paint.textSize = 10f
                    if (!businessProfile?.email.isNullOrBlank()) {
                        canvas.drawText(businessProfile?.email ?: "", MARGIN, 65f, paint)
                    }
                    if (!businessProfile?.phone.isNullOrBlank()) {
                        canvas.drawText(businessProfile?.phone ?: "", MARGIN, 80f, paint)
                    }

                    titlePaint.textSize = 24f
                    val invText = "INVOICE"
                    val invWidth = titlePaint.measureText(invText)
                    canvas.drawText(invText, PAGE_WIDTH - MARGIN - invWidth, 50f, titlePaint)

                    paint.textSize = 11f
                    val numText = invoice.invoiceNumber
                    val numWidth = paint.measureText(numText)
                    canvas.drawText(numText, PAGE_WIDTH - MARGIN - numWidth, 75f, paint)

                    y = 135f
                }
                InvoiceTemplate.BUSINESS -> {
                    // Corporate boxed header
                    titlePaint.color = accentColorInt
                    titlePaint.textSize = 22f
                    canvas.drawText(businessProfile?.businessName ?: "Business", MARGIN, y + 25f, titlePaint)

                    paint.color = Color.DKGRAY
                    paint.textSize = 10f
                    canvas.drawText(businessProfile?.address ?: "", MARGIN, y + 42f, paint)
                    canvas.drawText("Tax ID: ${businessProfile?.taxNumber ?: "N/A"}", MARGIN, y + 56f, paint)

                    titlePaint.textSize = 26f
                    val invText = "TAX INVOICE"
                    val invWidth = titlePaint.measureText(invText)
                    canvas.drawText(invText, PAGE_WIDTH - MARGIN - invWidth, y + 25f, titlePaint)

                    paint.textSize = 11f
                    val numText = "No: ${invoice.invoiceNumber}"
                    val numWidth = paint.measureText(numText)
                    canvas.drawText(numText, PAGE_WIDTH - MARGIN - numWidth, y + 45f, paint)

                    y += 75f
                    paint.color = Color.LTGRAY
                    paint.strokeWidth = 1f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint)
                    y += 15f
                }
                InvoiceTemplate.CLEAN -> {
                    // Minimalist elegant header
                    titlePaint.color = accentColorInt
                    titlePaint.textSize = 22f
                    canvas.drawText("INVOICE", MARGIN, y + 20f, titlePaint)

                    paint.color = Color.GRAY
                    paint.textSize = 11f
                    canvas.drawText(invoice.invoiceNumber, MARGIN, y + 36f, paint)

                    titlePaint.color = Color.BLACK
                    titlePaint.textSize = 16f
                    val bizName = businessProfile?.businessName ?: "Smart Money"
                    val bizWidth = titlePaint.measureText(bizName)
                    canvas.drawText(bizName, PAGE_WIDTH - MARGIN - bizWidth, y + 20f, titlePaint)

                    paint.textSize = 10f
                    val contact = listOfNotNull(businessProfile?.email, businessProfile?.phone).joinToString(" · ")
                    val contactWidth = paint.measureText(contact)
                    canvas.drawText(contact, PAGE_WIDTH - MARGIN - contactWidth, y + 36f, paint)

                    y += 60f
                    paint.color = Color.parseColor("#E0E6ED")
                    paint.strokeWidth = 1f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint)
                    y += 15f
                }
            }

            // 2. Customer & Date Meta Block
            if (pageIndex == 0) {
                // Left Column: Bill To
                titlePaint.color = Color.parseColor("#505C68")
                titlePaint.textSize = 9f
                canvas.drawText("BILLED TO", MARGIN, y + 10f, titlePaint)

                titlePaint.color = Color.BLACK
                titlePaint.textSize = 13f
                canvas.drawText(customer?.name ?: "Valued Customer", MARGIN, y + 26f, titlePaint)

                paint.color = Color.DKGRAY
                paint.textSize = 10f
                var custY = y + 40f
                if (!customer?.company.isNullOrBlank()) {
                    canvas.drawText(customer?.company ?: "", MARGIN, custY, paint)
                    custY += 14f
                }
                if (!customer?.email.isNullOrBlank()) {
                    canvas.drawText(customer?.email ?: "", MARGIN, custY, paint)
                    custY += 14f
                }
                if (!customer?.phone.isNullOrBlank()) {
                    canvas.drawText(customer?.phone ?: "", MARGIN, custY, paint)
                    custY += 14f
                }

                // Right Column: Dates & Status
                val metaX = PAGE_WIDTH - MARGIN - 140f
                titlePaint.color = Color.parseColor("#505C68")
                titlePaint.textSize = 9f
                canvas.drawText("DATE ISSUED", metaX, y + 10f, titlePaint)
                paint.color = Color.BLACK
                paint.textSize = 10f
                canvas.drawText(invoiceDateStr, metaX, y + 24f, paint)

                titlePaint.color = Color.parseColor("#505C68")
                titlePaint.textSize = 9f
                canvas.drawText("DUE DATE", metaX, y + 40f, titlePaint)
                paint.color = Color.BLACK
                paint.textSize = 10f
                canvas.drawText(dueDateStr, metaX, y + 54f, paint)

                y += 75f
            }

            // 3. Table Header
            paint.color = Color.parseColor("#F1F4F8")
            val tableWidth = PAGE_WIDTH - (MARGIN * 2)
            canvas.drawRect(MARGIN, y, MARGIN + tableWidth, y + 24f, paint)

            titlePaint.color = Color.parseColor("#222A32")
            titlePaint.textSize = 9f
            canvas.drawText("DESCRIPTION", MARGIN + 10f, y + 16f, titlePaint)
            canvas.drawText("QTY", MARGIN + 260f, y + 16f, titlePaint)
            canvas.drawText("UNIT PRICE", MARGIN + 310f, y + 16f, titlePaint)
            canvas.drawText("DISCOUNT", MARGIN + 390f, y + 16f, titlePaint)
            canvas.drawText("AMOUNT", MARGIN + tableWidth - 55f, y + 16f, titlePaint)

            y += 24f

            // 4. Table Rows
            val startIndex = pageIndex * itemsPerPage
            val endIndex = (startIndex + itemsPerPage).coerceAtMost(items.size)
            val pageItems = items.subList(startIndex, endIndex)

            paint.color = Color.BLACK
            paint.textSize = 10f

            for (i in pageItems.indices) {
                val item = pageItems[i]
                val lineCalc = InvoiceCalculator.calculateLine(item, invoice.currency)

                val rowY = y + 18f
                // Zebra row for modern template
                if (invoice.template == InvoiceTemplate.MODERN && i % 2 == 1) {
                    val zebraPaint = Paint().apply { color = Color.parseColor("#F9FAFC") }
                    canvas.drawRect(MARGIN, y, MARGIN + tableWidth, y + 26f, zebraPaint)
                }

                // Description
                val desc = item.description
                canvas.drawText(desc.take(34), MARGIN + 10f, rowY, paint)

                // Qty
                val qtyStr = String.format(Locale.getDefault(), "%.1f", item.quantityMilli / 1000.0)
                canvas.drawText(qtyStr, MARGIN + 260f, rowY, paint)

                // Unit Price
                val unitPriceStr = Money(item.unitPriceMinor, invoice.currency).format(false)
                canvas.drawText(unitPriceStr, MARGIN + 310f, rowY, paint)

                // Discount
                val discStr = if (lineCalc.discount.minorUnits > 0) lineCalc.discount.format(false) else "—"
                canvas.drawText(discStr, MARGIN + 390f, rowY, paint)

                // Line Total
                val amountStr = lineCalc.total.format(false)
                val amountWidth = paint.measureText(amountStr)
                canvas.drawText(amountStr, MARGIN + tableWidth - 10f - amountWidth, rowY, paint)

                y += 26f

                // Row divider
                val divPaint = Paint().apply {
                    color = Color.parseColor("#EDF1F5")
                    strokeWidth = 0.5f
                }
                canvas.drawLine(MARGIN, y, MARGIN + tableWidth, y, divPaint)
            }

            // 5. Totals Block (on last page)
            if (pageIndex == pagesCount - 1) {
                y += 15f
                val totalsLeft = PAGE_WIDTH - MARGIN - 210f
                val totalsWidth = 210f

                // Background card for totals
                paint.color = Color.parseColor("#F8FAFC")
                val totalCardRect = RectF(totalsLeft, y, totalsLeft + totalsWidth, y + 105f)
                canvas.drawRoundRect(totalCardRect, 6f, 6f, paint)

                var totY = y + 20f
                paint.color = Color.DKGRAY
                paint.textSize = 10f
                canvas.drawText("Subtotal", totalsLeft + 12f, totY, paint)
                val subStr = totals.subtotal.format()
                canvas.drawText(subStr, totalsLeft + totalsWidth - 12f - paint.measureText(subStr), totY, paint)

                if (totals.discountTotal.minorUnits > 0) {
                    totY += 16f
                    canvas.drawText("Discount", totalsLeft + 12f, totY, paint)
                    val discStr = "-${totals.discountTotal.format()}"
                    canvas.drawText(discStr, totalsLeft + totalsWidth - 12f - paint.measureText(discStr), totY, paint)
                }

                if (totals.taxTotal.minorUnits > 0) {
                    totY += 16f
                    canvas.drawText("Tax", totalsLeft + 12f, totY, paint)
                    val taxStr = totals.taxTotal.format()
                    canvas.drawText(taxStr, totalsLeft + totalsWidth - 12f - paint.measureText(taxStr), totY, paint)
                }

                totY += 22f
                val divP = Paint().apply {
                    color = Color.parseColor("#CBD5E1")
                    strokeWidth = 1f
                }
                canvas.drawLine(totalsLeft + 10f, totY - 8f, totalsLeft + totalsWidth - 10f, totY - 8f, divP)

                titlePaint.color = accentColorInt
                titlePaint.textSize = 13f
                canvas.drawText("Total", totalsLeft + 12f, totY + 4f, titlePaint)
                val totalStr = totals.total.format()
                titlePaint.textSize = 14f
                canvas.drawText(totalStr, totalsLeft + totalsWidth - 12f - titlePaint.measureText(totalStr), totY + 4f, titlePaint)

                // Payment balance if partial payment exists
                if (invoice.amountPaidMinor > 0) {
                    totY += 18f
                    paint.textSize = 10f
                    canvas.drawText("Paid to date: ${Money(invoice.amountPaidMinor, invoice.currency).format()}", totalsLeft + 12f, totY, paint)
                    totY += 14f
                    titlePaint.color = Color.parseColor("#B3261E")
                    titlePaint.textSize = 11f
                    canvas.drawText("Balance Due: ${invoice.balanceDueMoney.format()}", totalsLeft + 12f, totY, titlePaint)
                }

                // Notes & Payment Instructions on left
                var noteY = y + 10f
                if (invoice.notes.isNotBlank()) {
                    titlePaint.color = Color.parseColor("#505C68")
                    titlePaint.textSize = 9f
                    canvas.drawText("NOTES", MARGIN, noteY, titlePaint)
                    paint.color = Color.DKGRAY
                    paint.textSize = 9.5f
                    canvas.drawText(invoice.notes.take(50), MARGIN, noteY + 14f, paint)
                    noteY += 35f
                }

                if (invoice.paymentInstructions.isNotBlank()) {
                    titlePaint.color = Color.parseColor("#505C68")
                    titlePaint.textSize = 9f
                    canvas.drawText("PAYMENT INSTRUCTIONS", MARGIN, noteY, titlePaint)
                    paint.color = Color.DKGRAY
                    paint.textSize = 9.5f
                    canvas.drawText(invoice.paymentInstructions.take(50), MARGIN, noteY + 14f, paint)
                }
            }

            // 6. Page Footer
            paint.color = Color.GRAY
            paint.textSize = 8.5f
            val footerText = "Generated by Smart Money Manager · Page ${pageIndex + 1} of $pagesCount"
            canvas.drawText(footerText, MARGIN, PAGE_HEIGHT - 25f, paint)

            pdfDocument.finishPage(page)
        }

        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return outputFile
    }

    /**
     * Renders page 1 of the generated PDF as a Bitmap using native PdfRenderer.
     * This guarantees 100% fidelity between on-screen preview and the printed/shared PDF!
     */
    fun renderPdfPageToBitmap(pdfFile: File, pageIndex: Int = 0): Bitmap? {
        if (!pdfFile.exists()) return null
        return try {
            val fd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fd)
            if (pageIndex >= renderer.pageCount) {
                renderer.close()
                fd.close()
                return null
            }
            val page = renderer.openPage(pageIndex)
            // Render at high resolution (1.5x of A4 points = 892 x 1263)
            val bitmap = Bitmap.createBitmap(892, 1263, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            renderer.close()
            fd.close()
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Generates a monthly financial report PDF (PRD §21 & §47).
     */
    fun generateMonthlyReportPdf(
        context: Context,
        monthName: String,
        incomeTotal: Money,
        expenseTotal: Money,
        netTotal: Money,
        topCategory: String,
        budgetUsedPct: Int,
        savingsTotal: Money
    ): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFakeBoldText = true }

        // Top Header
        paint.color = 0xFF0F4C81.toInt()
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 120f, paint)

        titlePaint.color = Color.WHITE
        titlePaint.textSize = 22f
        canvas.drawText("$monthName FINANCIAL SUMMARY", MARGIN, 55f, titlePaint)
        paint.color = Color.WHITE
        paint.textSize = 11f
        canvas.drawText("Smart Money Manager · Monthly Performance Report", MARGIN, 80f, paint)

        var y = 160f
        fun drawMetricRow(label: String, value: String, isBold: Boolean = false, colorHex: String = "#14191F") {
            paint.color = Color.parseColor("#505C68")
            paint.textSize = 12f
            canvas.drawText(label, MARGIN + 20f, y, paint)

            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 14f
                color = Color.parseColor(colorHex)
                if (isBold) isFakeBoldText = true
            }
            val valWidth = valPaint.measureText(value)
            canvas.drawText(value, PAGE_WIDTH - MARGIN - 20f - valWidth, y, valPaint)

            y += 12f
            val divP = Paint().apply {
                color = Color.parseColor("#EDF1F5")
                strokeWidth = 1f
            }
            canvas.drawLine(MARGIN + 20f, y, PAGE_WIDTH - MARGIN - 20f, y, divP)
            y += 28f
        }

        drawMetricRow("Total Income", incomeTotal.format(), true, "#1B7F4B")
        drawMetricRow("Total Expenses", expenseTotal.format(), true, "#B3261E")
        drawMetricRow("Net Remaining", netTotal.format(), true, if (netTotal.minorUnits >= 0) "#1B7F4B" else "#B3261E")
        drawMetricRow("Top Spending Category", topCategory)
        drawMetricRow("Budget Used", "$budgetUsedPct%", false, if (budgetUsedPct > 100) "#B3261E" else "#1B7F4B")
        drawMetricRow("Savings Progress", savingsTotal.format())

        // Footer
        paint.color = Color.GRAY
        paint.textSize = 9f
        canvas.drawText("Generated by Smart Money Manager · Protected with Android Security", MARGIN, PAGE_HEIGHT - 30f, paint)

        pdfDocument.finishPage(page)

        val outputDir = File(context.cacheDir, "exports")
        if (!outputDir.exists()) outputDir.mkdirs()
        val outputFile = File(outputDir, "Report_${monthName.replace(" ", "_")}.pdf")
        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return outputFile
    }
}
