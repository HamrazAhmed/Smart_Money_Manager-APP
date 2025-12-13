package com.example.ui.screens.invoices

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ai.SmartAiAssist
import com.example.domain.calc.InvoiceCalculator
import com.example.domain.model.Customer
import com.example.domain.model.DisplayStatus
import com.example.domain.model.Invoice
import com.example.domain.model.InvoiceItem
import com.example.domain.model.InvoiceStatus
import com.example.domain.model.InvoiceTemplate
import com.example.domain.model.Money
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusChip
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesListScreen(
    invoices: List<Invoice>,
    customers: List<Customer>,
    onCreateInvoiceClick: () -> Unit,
    onManageCustomersClick: () -> Unit,
    onInvoiceClick: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<DisplayStatus?>(null) }
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }

    val customerMap = remember(customers) { customers.associateBy { it.customerId } }

    val filtered = remember(invoices, searchQuery, selectedFilter, todayEpochDay) {
        invoices.filter { inv ->
            val displayStatus = inv.getDisplayStatus(todayEpochDay)
            val matchesFilter = selectedFilter == null || displayStatus == selectedFilter
            val cust = customerMap[inv.customerId]
            val matchesSearch = if (searchQuery.isBlank()) true else {
                inv.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                        (cust?.name?.contains(searchQuery, ignoreCase = true) == true) ||
                        (cust?.company?.contains(searchQuery, ignoreCase = true) == true)
            }
            matchesFilter && matchesSearch
        }
    }

    val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Invoices", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = onManageCustomersClick, modifier = Modifier.testTag("manage_customers_btn")) {
                        Icon(imageVector = Icons.Default.Group, contentDescription = "Customers")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateInvoiceClick,
                modifier = Modifier.testTag("create_invoice_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Create Invoice")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search invoice number or customer...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("invoice_search_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All") }
                )
                DisplayStatus.entries.forEach { status ->
                    FilterChip(
                        selected = selectedFilter == status,
                        onClick = { selectedFilter = status },
                        label = { Text(status.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Description,
                    title = if (invoices.isEmpty()) "No invoices yet" else "No matching invoices",
                    description = if (invoices.isEmpty()) "Create your first professional invoice with accurate totals and PDF output." else "Try adjusting your search query or filter chips.",
                    buttonText = if (invoices.isEmpty()) "Create Invoice" else null,
                    onButtonClick = if (invoices.isEmpty()) onCreateInvoiceClick else null
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.invoiceId }) { inv ->
                        val displayStatus = inv.getDisplayStatus(todayEpochDay)
                        val customer = customerMap[inv.customerId]
                        val issueDateStr = dateFormat.format(Date(inv.invoiceDateEpochDay * 86400000L))
                        val dueDateStr = dateFormat.format(Date(inv.dueDateEpochDay * 86400000L))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInvoiceClick(inv.invoiceId) }
                                .testTag("invoice_card_${inv.invoiceNumber}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = inv.invoiceNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    StatusChip(status = displayStatus)
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = customer?.name ?: "Customer",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = "Issued $issueDateStr · Due $dueDateStr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = inv.totalMoney.format(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceEditorScreen(
    suggestedInvoiceNumber: String,
    customers: List<Customer>,
    currency: String,
    initialInvoice: Invoice? = null,
    initialItems: List<InvoiceItem> = emptyList(),
    onSaveInvoice: (
        invoiceNumber: String,
        customerId: String,
        invoiceDateEpochDay: Long,
        dueDateEpochDay: Long,
        template: InvoiceTemplate,
        items: List<InvoiceItem>,
        notes: String,
        paymentInstructions: String,
        previewImmediately: Boolean
    ) -> Unit,
    onAddNewCustomer: (name: String, email: String, phone: String) -> Customer,
    onBack: () -> Unit
) {
    var invoiceNumber by remember { mutableStateOf(initialInvoice?.invoiceNumber ?: suggestedInvoiceNumber) }
    var selectedCustomer by remember {
        mutableStateOf<Customer?>(
            initialInvoice?.let { inv -> customers.find { it.customerId == inv.customerId } }
                ?: customers.firstOrNull()
        )
    }
    var invoiceDateEpochDay by remember {
        mutableStateOf(initialInvoice?.invoiceDateEpochDay ?: LocalDate.now().toEpochDay())
    }
    var dueDateEpochDay by remember {
        mutableStateOf(initialInvoice?.dueDateEpochDay ?: LocalDate.now().plusDays(14).toEpochDay())
    }
    var selectedTemplate by remember {
        mutableStateOf(initialInvoice?.template ?: InvoiceTemplate.CLEAN)
    }
    var notes by remember {
        mutableStateOf(initialInvoice?.notes ?: "Thank you for your business!")
    }
    var paymentInstructions by remember {
        mutableStateOf(initialInvoice?.paymentInstructions ?: "Please send payment via bank transfer.")
    }

    // Invoice Items
    var itemsList by remember {
        mutableStateOf(
            if (initialItems.isNotEmpty()) initialItems
            else listOf(
                InvoiceItem(
                    itemId = UUID.randomUUID().toString(),
                    invoiceId = "",
                    position = 0,
                    description = "Professional Services",
                    quantityMilli = 1000L,
                    unitPriceMinor = 1500000L // 15,000
                )
            )
        )
    }

    var showAddItemSheet by remember { mutableStateOf(false) }
    var showNewCustomerDialog by remember { mutableStateOf(false) }

    // Live Totals calculation using pure domain InvoiceCalculator
    val liveTotals = remember(itemsList, currency) {
        InvoiceCalculator.calculate(itemsList, currency)
    }

    // New Customer Dialog
    if (showNewCustomerDialog) {
        var custName by remember { mutableStateOf("") }
        var custEmail by remember { mutableStateOf("") }
        var custPhone by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNewCustomerDialog = false },
            title = { Text("New Customer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = custName, onValueChange = { custName = it }, label = { Text("Customer Name*") })
                    OutlinedTextField(value = custEmail, onValueChange = { custEmail = it }, label = { Text("Email (Optional)") })
                    OutlinedTextField(value = custPhone, onValueChange = { custPhone = it }, label = { Text("Phone (Optional)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (custName.isNotBlank()) {
                        val created = onAddNewCustomer(custName, custEmail, custPhone)
                        selectedCustomer = created
                        showNewCustomerDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCustomerDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Add / Edit Item Bottom Sheet
    if (showAddItemSheet) {
        var itemDesc by remember { mutableStateOf("") }
        var itemQtyText by remember { mutableStateOf("1.0") }
        var itemPriceText by remember { mutableStateOf("") }
        var itemTaxBps by remember { mutableStateOf(0) }
        var itemDiscBps by remember { mutableStateOf(0) }

        ModalBottomSheet(
            onDismissRequest = { showAddItemSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Add Line Item", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = itemDesc,
                    onValueChange = { itemDesc = it },
                    label = { Text("Description*") },
                    placeholder = { Text("e.g. Website Design") },
                    modifier = Modifier.fillMaxWidth().testTag("item_desc_input")
                )

                // AI Wording Suggestion Button
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {
                            val (title, detail) = SmartAiAssist.suggestInvoiceItemWording(itemDesc)
                            itemDesc = "$title - $detail"
                        },
                        label = { Text("AI Suggest Wording") },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = itemQtyText,
                        onValueChange = { itemQtyText = it },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("item_qty_input")
                    )
                    OutlinedTextField(
                        value = itemPriceText,
                        onValueChange = { itemPriceText = it },
                        label = { Text("Unit Price ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.5f).testTag("item_price_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = if (itemTaxBps > 0) (itemTaxBps / 100).toString() else "",
                        onValueChange = { itemTaxBps = (it.toIntOrNull() ?: 0) * 100 },
                        label = { Text("Tax (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (itemDiscBps > 0) (itemDiscBps / 100).toString() else "",
                        onValueChange = { itemDiscBps = (it.toIntOrNull() ?: 0) * 100 },
                        label = { Text("Discount (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val qtyMilli = (itemQtyText.toDoubleOrNull() ?: 1.0).times(1000).toLong()
                        val unitPriceMinor = Money.parseString(itemPriceText, currency)?.minorUnits ?: 0L
                        if (itemDesc.isNotBlank() && qtyMilli > 0 && unitPriceMinor >= 0) {
                            val newItem = InvoiceItem(
                                itemId = UUID.randomUUID().toString(),
                                invoiceId = "",
                                position = itemsList.size,
                                description = itemDesc,
                                quantityMilli = qtyMilli,
                                unitPriceMinor = unitPriceMinor,
                                taxBps = itemTaxBps,
                                discountBps = itemDiscBps
                            )
                            itemsList = itemsList + newItem
                            showAddItemSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_add_item_btn")
                ) {
                    Text("Add Item to Invoice")
                }
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initialInvoice != null) "Edit Invoice" else "New Invoice", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_btn")) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            // Sticky Totals Bar
            Surface(
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().imePadding()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Amount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(liveTotals.total.format(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val cust = selectedCustomer ?: if (customers.isNotEmpty()) customers.first() else null
                                    if (cust != null && itemsList.isNotEmpty()) {
                                        onSaveInvoice(
                                            invoiceNumber,
                                            cust.customerId,
                                            invoiceDateEpochDay,
                                            dueDateEpochDay,
                                            selectedTemplate,
                                            itemsList,
                                            notes,
                                            paymentInstructions,
                                            false // save draft only
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("save_draft_btn")
                            ) {
                                Text("Draft")
                            }
                            Button(
                                onClick = {
                                    val cust = selectedCustomer ?: if (customers.isNotEmpty()) customers.first() else null
                                    if (cust != null && itemsList.isNotEmpty()) {
                                        onSaveInvoice(
                                            invoiceNumber,
                                            cust.customerId,
                                            invoiceDateEpochDay,
                                            dueDateEpochDay,
                                            selectedTemplate,
                                            itemsList,
                                            notes,
                                            paymentInstructions,
                                            true // preview & generate
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("preview_and_pdf_btn")
                            ) {
                                Text("Preview & PDF")
                            }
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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Invoice Number & Dates Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = invoiceNumber,
                        onValueChange = { invoiceNumber = it },
                        label = { Text("Invoice Number*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("invoice_number_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = "Today",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Issue Date") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = "+14 Days",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Due Date") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Customer Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Customer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { showNewCustomerDialog = true }) {
                            Text("+ New Customer")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (customers.isEmpty()) {
                        Text("No customers found. Add your first customer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        var custExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = custExpanded,
                            onExpandedChange = { custExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedCustomer?.name ?: "Select Customer",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Bill To") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = custExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = custExpanded,
                                onDismissRequest = { custExpanded = false }
                            ) {
                                customers.forEach { cust ->
                                    DropdownMenuItem(
                                        text = { Text("${cust.name} ${if (cust.company.isNotBlank()) "(${cust.company})" else ""}") },
                                        onClick = {
                                            selectedCustomer = cust
                                            custExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Items Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Line Items (${itemsList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { showAddItemSheet = true },
                            modifier = Modifier.testTag("add_item_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    itemsList.forEachIndexed { index, item ->
                        val lineResult = InvoiceCalculator.calculateLine(item, currency)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.description, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text("${item.quantityMilli / 1000.0} × ${Money(item.unitPriceMinor, currency).format()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(lineResult.total.format(), fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = { itemsList = itemsList.filterIndexed { i, _ -> i != index } }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete item", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 4. Template Selection
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Invoice Template", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InvoiceTemplate.entries.forEach { tmpl ->
                            val isSel = selectedTemplate == tmpl
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedTemplate = tmpl },
                                label = { Text(tmpl.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }

            // 5. Notes & Instructions
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paymentInstructions,
                        onValueChange = { paymentInstructions = it },
                        label = { Text("Payment Instructions") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicePreviewScreen(
    invoice: Invoice,
    previewBitmap: Bitmap?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onGeneratePdf: () -> Unit,
    onShare: () -> Unit,
    onMarkPaid: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Invoice ${invoice.invoiceNumber}", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("preview_back_btn")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("preview_share_btn")) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onMarkPaid,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Record Payment")
                    }
                    Button(
                        onClick = onShare,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("generate_and_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFE2E8F0))
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            if (previewBitmap != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .clip(RoundedCornerShape(4.dp)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Invoice PDF Preview",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(0.92f).padding(32.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Rendering Invoice Preview...", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailScreen(
    invoice: Invoice,
    customer: Customer?,
    items: List<InvoiceItem>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onPreviewPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onRecordPayment: (Long) -> Unit,
    onGeneratePaymentReminder: (tone: SmartAiAssist.ReminderTone) -> Unit,
    onDelete: () -> Unit
) {
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }
    val displayStatus = invoice.getDisplayStatus(todayEpochDay)

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Invoice?") },
            text = { Text("This will permanently remove invoice ${invoice.invoiceNumber} and its generated PDF.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showPaymentDialog) {
        var paymentStr by remember { mutableStateOf((invoice.balanceDueMoney.minorUnits / 100.0).toString()) }

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Record Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Balance Due: ${invoice.balanceDueMoney.format()}")
                    OutlinedTextField(
                        value = paymentStr,
                        onValueChange = { paymentStr = it },
                        label = { Text("Amount Paid (${invoice.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amountMinor = Money.parseString(paymentStr, invoice.currency)?.minorUnits ?: 0L
                    if (amountMinor > 0) {
                        onRecordPayment(amountMinor)
                        showPaymentDialog = false
                    }
                }) { Text("Confirm Payment") }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showReminderDialog) {
        var selectedTone by remember { mutableStateOf(SmartAiAssist.ReminderTone.FRIENDLY) }
        var generatedText by remember {
            mutableStateOf(
                SmartAiAssist.generatePaymentReminder(
                    invoice.invoiceNumber,
                    customer?.name ?: "Customer",
                    dateFormat.format(Date(invoice.dueDateEpochDay * 86400000L)),
                    invoice.balanceDueMoney,
                    "Smart Money",
                    selectedTone
                )
            )
        }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("AI Payment Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Tone:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmartAiAssist.ReminderTone.entries.forEach { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = {
                                    selectedTone = tone
                                    generatedText = SmartAiAssist.generatePaymentReminder(
                                        invoice.invoiceNumber,
                                        customer?.name ?: "Customer",
                                        dateFormat.format(Date(invoice.dueDateEpochDay * 86400000L)),
                                        invoice.balanceDueMoney,
                                        "Smart Money",
                                        tone
                                    )
                                },
                                label = { Text(tone.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = generatedText,
                        onValueChange = { generatedText = it },
                        label = { Text("Editable Message") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 8
                    )
                    Text("AI-generated draft. Review before sending. Nothing is sent automatically.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = { showReminderDialog = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("Close") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(invoice.invoiceNumber, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onDuplicate) { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate") }
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                    IconButton(onClick = { showDeleteConfirm = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Status & Total
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(invoice.invoiceNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        StatusChip(status = displayStatus)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(invoice.totalMoney.format(), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    if (invoice.amountPaidMinor > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Paid: ${invoice.amountPaidMoney.format()} · Due: ${invoice.balanceDueMoney.format()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onPreviewPdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF")
                }
                Button(onClick = onSharePdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share")
                }
                Button(onClick = { showPaymentDialog = true }, modifier = Modifier.weight(1.2f)) {
                    Text("Mark Paid")
                }
            }

            // Reminder Button
            OutlinedButton(
                onClick = { showReminderDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate AI Payment Reminder")
            }

            // Customer Details Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Customer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(customer?.name ?: "Customer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!customer?.company.isNullOrBlank()) Text(customer?.company ?: "", style = MaterialTheme.typography.bodyMedium)
                    if (!customer?.email.isNullOrBlank()) Text(customer?.email ?: "", style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Items breakdown
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    items.forEach { item ->
                        val line = InvoiceCalculator.calculateLine(item, invoice.currency)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(item.description, fontWeight = FontWeight.Medium)
                                Text("${item.quantityMilli / 1000.0} × ${Money(item.unitPriceMinor, invoice.currency).format()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(line.total.format(), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
