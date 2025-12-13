package com.example.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.AppDatabase
import com.example.data.db.BudgetEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.InvoiceEntity
import com.example.data.db.SavingsGoalEntity
import com.example.data.db.TransactionEntity
import com.example.data.drive.GoogleDriveSyncManager
import com.example.domain.model.InvoiceStatus
import com.example.domain.model.Money
import com.example.domain.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupAndExportManager {

    /**
     * Exports transactions to CSV file with UTF-8 BOM, RFC 4180 escaping, and formula injection mitigation.
     */
    suspend fun exportTransactionsToCsv(context: Context, userId: String): File = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context, userId)
        val transactions = db.transactionDao().getAllTransactions(userId).first()

        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()
        val file = File(exportDir, "transactions_${System.currentTimeMillis()}.csv")

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        FileOutputStream(file).bufferedWriter(Charsets.UTF_8).use { writer ->
            // Excel UTF-8 BOM
            writer.write("\uFEFF")
            // Header
            writer.write("Date,Type,Category,Description,Amount,Currency,Payment Method,Note\n")

            for (tx in transactions) {
                val dateStr = dateFormat.format(Date(tx.dateEpochDay * 86400000L))
                val typeStr = tx.type.name
                val categoryStr = escapeCsvCell(tx.categoryName)
                val descStr = escapeCsvCell(tx.description)
                val amountStr = Money(tx.amountMinor, tx.currency).toBigDecimal().toPlainString()
                val currencyStr = tx.currency
                val methodStr = escapeCsvCell(tx.paymentMethod)
                val noteStr = escapeCsvCell(tx.note)

                writer.write("$dateStr,$typeStr,$categoryStr,$descStr,$amountStr,$currencyStr,$methodStr,$noteStr\n")
            }
        }
        file
    }

    private fun escapeCsvCell(value: String): String {
        var clean = value
        // Prevent formula injection in spreadsheets (=, +, -, @)
        if (clean.startsWith("=") || clean.startsWith("+") || clean.startsWith("-") || clean.startsWith("@")) {
            clean = "'$clean"
        }
        return if (clean.contains(",") || clean.contains("\"") || clean.contains("\n") || clean.contains("\r")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    /**
     * Exports all database tables to structured JSON.
     */
    suspend fun exportAllDataToJson(context: Context, userId: String): File = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context, userId)
        val root = JSONObject()
        root.put("app", "Smart Money Manager")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("userId", userId)

        // Transactions
        val txs = db.transactionDao().getAllTransactions(userId).first()
        val txArray = JSONArray()
        for (t in txs) {
            val obj = JSONObject()
            obj.put("id", t.transactionId)
            obj.put("type", t.type.name)
            obj.put("amountMinor", t.amountMinor)
            obj.put("currency", t.currency)
            obj.put("categoryName", t.categoryName)
            obj.put("description", t.description)
            obj.put("dateEpochDay", t.dateEpochDay)
            obj.put("paymentMethod", t.paymentMethod)
            obj.put("note", t.note)
            txArray.put(obj)
        }
        root.put("transactions", txArray)

        // Invoices
        val invoices = db.invoiceDao().getInvoices(userId).first()
        val invArray = JSONArray()
        for (inv in invoices) {
            val obj = JSONObject()
            obj.put("id", inv.invoiceId)
            obj.put("number", inv.invoiceNumber)
            obj.put("status", inv.status.name)
            obj.put("totalMinor", inv.totalMinor)
            obj.put("currency", inv.currency)
            obj.put("invoiceDate", inv.invoiceDateEpochDay)
            obj.put("dueDate", inv.dueDateEpochDay)
            invArray.put(obj)
        }
        root.put("invoices", invArray)

        // Customers
        val customers = db.customerDao().getCustomers(userId).first()
        val custArray = JSONArray()
        for (c in customers) {
            val obj = JSONObject()
            obj.put("id", c.customerId)
            obj.put("name", c.name)
            obj.put("company", c.company)
            obj.put("email", c.email)
            obj.put("phone", c.phone)
            custArray.put(obj)
        }
        root.put("customers", custArray)

        // Budgets
        val budgets = db.budgetDao().getBudgets(userId).first()
        val budArray = JSONArray()
        for (b in budgets) {
            val obj = JSONObject()
            obj.put("id", b.budgetId)
            obj.put("name", b.name)
            obj.put("amountMinor", b.amountMinor)
            budArray.put(obj)
        }
        root.put("budgets", budArray)

        // Goals
        val goals = db.savingsGoalDao().getGoals(userId).first()
        val goalArray = JSONArray()
        for (g in goals) {
            val obj = JSONObject()
            obj.put("id", g.goalId)
            obj.put("name", g.name)
            obj.put("targetMinor", g.targetMinor)
            obj.put("currentMinor", g.currentMinor)
            goalArray.put(obj)
        }
        root.put("savingsGoals", goalArray)

        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()
        val file = File(exportDir, "backup_unencrypted_${System.currentTimeMillis()}.json")
        file.writeText(root.toString(2), Charsets.UTF_8)
        file
    }

    /**
     * Creates an encrypted backup file using PBKDF2-HMAC-SHA256 and AES-256-GCM.
     */
    suspend fun createEncryptedBackup(context: Context, userId: String, passphrase: String): File = withContext(Dispatchers.IO) {
        val jsonFile = exportAllDataToJson(context, userId)
        val plaintext = jsonFile.readBytes()

        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)

        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 600000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val secretKey = SecretKeySpec(keyBytes, "AES")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext)

        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()
        val backupFile = File(exportDir, "smm_backup_${System.currentTimeMillis()}.smmbak")

        FileOutputStream(backupFile).use { out ->
            // Header: Magic "SMMB" (4 bytes) + salt (16 bytes) + iv (12 bytes) + ciphertext
            out.write("SMMB".toByteArray(Charsets.US_ASCII))
            out.write(salt)
            out.write(iv)
            out.write(ciphertext)
        }
        jsonFile.delete()
        backupFile
    }

    /**
     * Restores encrypted backup bytes into SQLite database using PBKDF2-HMAC-SHA256 and AES-256-GCM
     */
    suspend fun restoreFromEncryptedBackup(
        context: Context,
        userId: String,
        passphrase: String,
        backupBytes: ByteArray
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            if (backupBytes.size < 32) {
                return@withContext Result.failure(IllegalArgumentException("Backup payload is too short or corrupted."))
            }

            val magic = String(backupBytes.copyOfRange(0, 4), Charsets.US_ASCII)
            if (magic != "SMMB") {
                return@withContext Result.failure(IllegalArgumentException("Invalid file header: not a valid SMM backup."))
            }

            val salt = backupBytes.copyOfRange(4, 20)
            val iv = backupBytes.copyOfRange(20, 32)
            val ciphertext = backupBytes.copyOfRange(32, backupBytes.size)

            val spec = PBEKeySpec(passphrase.toCharArray(), salt, 600000, 256)
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            val secretKey = SecretKeySpec(keyBytes, "AES")

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            val plaintext = cipher.doFinal(ciphertext)

            val jsonStr = String(plaintext, Charsets.UTF_8)
            val root = JSONObject(jsonStr)

            val db = AppDatabase.getInstance(context, userId)
            var count = 0

            val txArray = root.optJSONArray("transactions")
            if (txArray != null) {
                for (i in 0 until txArray.length()) {
                    val obj = txArray.getJSONObject(i)
                    val tx = TransactionEntity(
                        transactionId = obj.getString("id"),
                        userId = userId,
                        type = TransactionType.valueOf(obj.optString("type", "EXPENSE")),
                        amountMinor = obj.optLong("amountMinor", 0L),
                        currency = obj.optString("currency", "PKR"),
                        categoryId = "cat_${obj.optString("categoryName", "default")}",
                        categoryName = obj.optString("categoryName", "General"),
                        categoryIcon = "category",
                        description = obj.optString("description", ""),
                        dateEpochDay = obj.optLong("dateEpochDay", 0L),
                        paymentMethod = obj.optString("paymentMethod", "Cash"),
                        note = obj.optString("note", "")
                    )
                    db.transactionDao().insert(tx)
                    count++
                }
            }

            val invArray = root.optJSONArray("invoices")
            if (invArray != null) {
                for (i in 0 until invArray.length()) {
                    val obj = invArray.getJSONObject(i)
                    val inv = InvoiceEntity(
                        invoiceId = obj.getString("id"),
                        userId = userId,
                        customerId = "cust_restored",
                        invoiceNumber = obj.optString("number", "INV-001"),
                        status = InvoiceStatus.valueOf(obj.optString("status", "DRAFT")),
                        totalMinor = obj.optLong("totalMinor", 0L),
                        currency = obj.optString("currency", "PKR"),
                        invoiceDateEpochDay = obj.optLong("invoiceDate", 0L),
                        dueDateEpochDay = obj.optLong("dueDate", 0L)
                    )
                    db.invoiceDao().insertInvoice(inv)
                    count++
                }
            }

            val custArray = root.optJSONArray("customers")
            if (custArray != null) {
                for (i in 0 until custArray.length()) {
                    val obj = custArray.getJSONObject(i)
                    val cust = CustomerEntity(
                        customerId = obj.getString("id"),
                        userId = userId,
                        name = obj.optString("name", "Customer"),
                        company = obj.optString("company", ""),
                        email = obj.optString("email", ""),
                        phone = obj.optString("phone", "")
                    )
                    db.customerDao().insert(cust)
                    count++
                }
            }

            val budArray = root.optJSONArray("budgets")
            if (budArray != null) {
                for (i in 0 until budArray.length()) {
                    val obj = budArray.getJSONObject(i)
                    val bud = BudgetEntity(
                        budgetId = obj.getString("id"),
                        userId = userId,
                        name = obj.optString("name", "Budget"),
                        amountMinor = obj.optLong("amountMinor", 0L),
                        currency = "PKR",
                        startDateEpochDay = 0L
                    )
                    db.budgetDao().insert(bud)
                    count++
                }
            }

            val goalArray = root.optJSONArray("savingsGoals")
            if (goalArray != null) {
                for (i in 0 until goalArray.length()) {
                    val obj = goalArray.getJSONObject(i)
                    val goal = SavingsGoalEntity(
                        goalId = obj.getString("id"),
                        userId = userId,
                        name = obj.optString("name", "Savings Goal"),
                        targetMinor = obj.optLong("targetMinor", 0L),
                        currentMinor = obj.optLong("currentMinor", 0L),
                        targetDateEpochDay = 0L
                    )
                    db.savingsGoalDao().insert(goal)
                    count++
                }
            }

            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushToGoogleDrive(
        context: Context,
        userId: String,
        passphrase: String,
        accessToken: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val backupFile = createEncryptedBackup(context, userId, passphrase)
            val bytes = backupFile.readBytes()
            val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            val driveManager = GoogleDriveSyncManager(context)
            driveManager.uploadToGoogleDrive(base64, accessToken)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromGoogleDrive(
        context: Context,
        userId: String,
        passphrase: String,
        accessToken: String?
    ): Result<Int> = withContext(Dispatchers.IO) {
        val driveManager = GoogleDriveSyncManager(context)
        val downloadResult = driveManager.downloadFromGoogleDrive(accessToken)
        if (downloadResult.isFailure) {
            return@withContext Result.failure(downloadResult.exceptionOrNull() ?: Exception("Failed to download from Drive"))
        }
        val base64 = downloadResult.getOrThrow()
        try {
            val bytes = android.util.Base64.decode(base64.trim(), android.util.Base64.NO_WRAP)
            restoreFromEncryptedBackup(context, userId, passphrase, bytes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Shares a file via Android's native share sheet using FileProvider.
     */
    fun shareFile(context: Context, file: File, mimeType: String, title: String = "Share") {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
