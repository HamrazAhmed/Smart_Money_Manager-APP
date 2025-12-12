package com.example.data.db

import androidx.room.TypeConverter
import com.example.domain.model.Frequency
import com.example.domain.model.InvoiceStatus
import com.example.domain.model.InvoiceTemplate
import com.example.domain.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromInvoiceStatus(value: InvoiceStatus): String = value.name

    @TypeConverter
    fun toInvoiceStatus(value: String): InvoiceStatus = InvoiceStatus.valueOf(value)

    @TypeConverter
    fun fromInvoiceTemplate(value: InvoiceTemplate): String = value.name

    @TypeConverter
    fun toInvoiceTemplate(value: String): InvoiceTemplate = InvoiceTemplate.valueOf(value)

    @TypeConverter
    fun fromFrequency(value: Frequency): String = value.name

    @TypeConverter
    fun toFrequency(value: String): Frequency = Frequency.valueOf(value)
}
