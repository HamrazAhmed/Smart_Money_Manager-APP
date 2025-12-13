package com.example.ui.screens.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.ai.SmartAiAssist
import com.example.domain.model.Category
import com.example.domain.model.Frequency
import com.example.domain.model.Money
import com.example.domain.model.Transaction
import com.example.domain.model.TransactionType
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    initialType: TransactionType = TransactionType.EXPENSE,
    currency: String = "PKR",
    categories: List<Category>,
    existingTransaction: Transaction? = null,
    onSaveTransaction: (
        type: TransactionType,
        amountMinor: Long,
        categoryId: String,
        categoryName: String,
        categoryIcon: String,
        description: String,
        dateEpochDay: Long,
        paymentMethod: String,
        note: String,
        recurringFrequency: Frequency?,
        addAnother: Boolean
    ) -> Unit,
    onClose: () -> Unit
) {
    var type by remember { mutableStateOf(existingTransaction?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            existingTransaction?.let { (it.amountMinor / 100.0).toString() } ?: ""
        )
    }
    var description by remember { mutableStateOf(existingTransaction?.description ?: "") }
    var note by remember { mutableStateOf(existingTransaction?.note ?: "") }
    var selectedCategory by remember {
        mutableStateOf<Category?>(
            existingTransaction?.let { tx -> categories.find { it.categoryId == tx.categoryId } }
                ?: categories.firstOrNull { it.type == type }
        )
    }
    var paymentMethod by remember { mutableStateOf(existingTransaction?.paymentMethod ?: "Cash") }
    var isRecurring by remember { mutableStateOf(false) }
    var recurringFrequency by remember { mutableStateOf(Frequency.MONTHLY) }
    var dateEpochDay by remember {
        mutableStateOf(existingTransaction?.dateEpochDay ?: LocalDate.now().toEpochDay())
    }

    var amountError by remember { mutableStateOf<String?>(null) }
    var suggestedCategoryName by remember { mutableStateOf<String?>(null) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(type) {
        val matching = categories.filter { it.type == type }
        if (selectedCategory == null || selectedCategory?.type != type) {
            selectedCategory = matching.firstOrNull()
        }
    }

    // AI/Local keyword category suggestions
    LaunchedEffect(description) {
        if (description.length >= 3) {
            val available = categories.filter { it.type == type }.map { it.name }
            suggestedCategoryName = SmartAiAssist.suggestCategory(description, available)
        } else {
            suggestedCategoryName = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (existingTransaction != null) "Edit Transaction"
                        else if (type == TransactionType.EXPENSE) "Add Expense" else "Add Income",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_add_tx")) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
            )
        },
        bottomBar = {
            // Sticky save buttons above keyboard
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (existingTransaction == null) {
                            OutlinedButton(
                                onClick = {
                                    val parsed = Money.parseString(amountText, currency)
                                    if (parsed == null || parsed.minorUnits <= 0) {
                                        amountError = "Enter an amount greater than 0"
                                        return@OutlinedButton
                                    }
                                    val cat = selectedCategory ?: categories.firstOrNull()
                                    if (cat != null) {
                                        onSaveTransaction(
                                            type,
                                            parsed.minorUnits,
                                            cat.categoryId,
                                            cat.name,
                                            cat.iconKey,
                                            description,
                                            dateEpochDay,
                                            paymentMethod,
                                            note,
                                            if (isRecurring) recurringFrequency else null,
                                            true // addAnother = true
                                        )
                                        amountText = ""
                                        description = ""
                                        note = ""
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("save_and_add_another_btn")
                            ) {
                                Text("Add Another")
                            }
                        }

                        Button(
                            onClick = {
                                val parsed = Money.parseString(amountText, currency)
                                if (parsed == null || parsed.minorUnits <= 0) {
                                    amountError = "Enter an amount greater than 0"
                                    return@Button
                                }
                                val cat = selectedCategory ?: categories.firstOrNull()
                                if (cat != null) {
                                    onSaveTransaction(
                                        type,
                                        parsed.minorUnits,
                                        cat.categoryId,
                                        cat.name,
                                        cat.iconKey,
                                        description,
                                        dateEpochDay,
                                        paymentMethod,
                                        note,
                                        if (isRecurring) recurringFrequency else null,
                                        false // addAnother = false
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("save_transaction_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                if (type == TransactionType.EXPENSE) "Save Expense" else "Save Income",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Type Toggle (Expense / Income)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == TransactionType.EXPENSE,
                    onClick = { type = TransactionType.EXPENSE },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Expense")
                }
                SegmentedButton(
                    selected = type == TransactionType.INCOME,
                    onClick = { type = TransactionType.INCOME },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Income")
                }
            }

            // 2. Big Amount Field (Hero interaction)
            Column {
                Text(
                    text = "Amount",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    leadingIcon = {
                        Text(
                            text = currency,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    },
                    placeholder = {
                        Text("0.00", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.outline)
                    },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = amountError != null,
                    supportingText = amountError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("tx_amount_field"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // 3. Category Horizontal Scroll Chips
            Column {
                Text(
                    text = if (type == TransactionType.EXPENSE) "Category" else "Source",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val matchingCategories = categories.filter { it.type == type }
                    matchingCategories.forEach { cat ->
                        val isSelected = selectedCategory?.categoryId == cat.categoryId
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name) },
                            leadingIcon = if (isSelected) {
                                { Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // 4. Description Field + AI Suggestion Chip
            Column {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    placeholder = { Text("e.g. Dinner with friends, Uber, Client payment") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_description_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                // AI Suggested Category Chip (PRD §40)
                if (suggestedCategoryName != null && suggestedCategoryName != selectedCategory?.name) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AssistChip(
                        onClick = {
                            val target = categories.find { it.name.equals(suggestedCategoryName, ignoreCase = true) }
                            if (target != null) {
                                selectedCategory = target
                            }
                        },
                        label = { Text("Suggested: $suggestedCategoryName (Tap to apply)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Suggestion",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("ai_category_suggestion_chip")
                    )
                }
            }

            // 5. Payment Method & Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                var paymentExpanded by remember { mutableStateOf(false) }
                val paymentMethods = listOf("Cash", "Card", "Bank Transfer", "Mobile Wallet", "Other")

                ExposedDropdownMenuBox(
                    expanded = paymentExpanded,
                    onExpandedChange = { paymentExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = paymentExpanded,
                        onDismissRequest = { paymentExpanded = false }
                    ) {
                        paymentMethods.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method) },
                                onClick = {
                                    paymentMethod = method
                                    paymentExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = "Today",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(20.dp))
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // 6. Notes (Optional)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (Optional)") },
                placeholder = { Text("Additional details...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_field"),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3
            )

            // 7. Recurring Option Toggle
            Surface(
                tonalElevation = 1.dp,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Recurring Transaction", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Automatically repeat this transaction", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isRecurring,
                            onCheckedChange = { isRecurring = it },
                            modifier = Modifier.testTag("recurring_switch")
                        )
                    }

                    if (isRecurring) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Frequency.entries.forEach { freq ->
                                val isSelected = recurringFrequency == freq
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { recurringFrequency = freq },
                                    label = { Text(freq.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}
