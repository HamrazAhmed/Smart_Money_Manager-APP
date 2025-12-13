package com.example.ui.screens.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.Budget
import com.example.domain.model.Category
import com.example.domain.model.Money
import com.example.domain.model.SavingsContribution
import com.example.domain.model.SavingsGoal
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.SemanticColors
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    currentMonthName: String,
    currency: String,
    overallBudget: Budget?,
    overallSpentMinor: Long,
    categoryBudgets: List<Pair<Budget, Long>>, // (Budget, SpentMinor)
    categories: List<Category>,
    onAddBudget: (name: String, amountMinor: Long, categoryId: String?, categoryName: String?) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onNavigateToSavingsGoals: () -> Unit,
    onNavigateToInsights: () -> Unit,
    onNavigateToReport: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddBudgetDialog(
            categories = categories,
            currency = currency,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, amountMinor, categoryId, categoryName ->
                showAddDialog = false
                onAddBudget(name, amountMinor, categoryId, categoryName)
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Budgets · $currentMonthName", fontWeight = FontWeight.SemiBold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_budget_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Budget")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Quick Navigation Links
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onNavigateToSavingsGoals,
                        modifier = Modifier.weight(1f).testTag("nav_goals_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Goals")
                    }
                    OutlinedButton(
                        onClick = onNavigateToInsights,
                        modifier = Modifier.weight(1f).testTag("nav_insights_btn")
                    ) {
                        Icon(imageVector = Icons.Default.PieChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Insights")
                    }
                    OutlinedButton(
                        onClick = onNavigateToReport,
                        modifier = Modifier.weight(1f).testTag("nav_report_btn")
                    ) {
                        Icon(imageVector = Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Report")
                    }
                }
            }

            // 2. Overall Budget Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("overall_budget_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Overall Monthly Budget",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (overallBudget != null) {
                            BudgetProgressBar(
                                spentMinor = overallSpentMinor,
                                budgetMinor = overallBudget.amountMinor,
                                currency = currency
                            )
                            val remaining = Money(overallBudget.amountMinor - overallSpentMinor, currency)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (remaining.minorUnits >= 0) "${remaining.format()} remaining"
                                else "Above planned limit by ${Money(-remaining.minorUnits, currency).format()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (remaining.minorUnits >= 0) SemanticColors.income else SemanticColors.expense,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "No overall budget set for this month.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { showAddDialog = true }) {
                                Text("Set Overall Budget")
                            }
                        }
                    }
                }
            }

            // 3. Category Budgets Header
            item {
                Text(
                    text = "Category Budgets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // 4. Category Budgets List
            if (categoryBudgets.isEmpty()) {
                item {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No category budgets configured.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { showAddDialog = true }) {
                                Text("+ Add Category Budget")
                            }
                        }
                    }
                }
            } else {
                items(categoryBudgets) { (budget, spentMinor) ->
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("budget_item_${budget.budgetId}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = budget.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { onDeleteBudget(budget.budgetId) }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            BudgetProgressBar(
                                spentMinor = spentMinor,
                                budgetMinor = budget.amountMinor,
                                currency = currency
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBudgetDialog(
    categories: List<Category>,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, amountMinor: Long, categoryId: String?, categoryName: String?) -> Unit
) {
    var isOverall by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull()) }
    var amountText by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isOverall,
                        onClick = { isOverall = false },
                        label = { Text("Category") }
                    )
                    FilterChip(
                        selected = isOverall,
                        onClick = { isOverall = true },
                        label = { Text("Overall") }
                    )
                }

                if (!isOverall) {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.name ?: "Select Category",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategory = cat
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text("Budget Limit ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(errorText ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = Money.parseString(amountText, currency)
                    if (parsed == null || parsed.minorUnits <= 0) {
                        errorText = "Enter a valid amount > 0"
                        return@Button
                    }
                    val name = if (isOverall) "Overall Budget" else (selectedCategory?.name ?: "Category Budget")
                    val catId = if (isOverall) null else selectedCategory?.categoryId
                    val catName = if (isOverall) null else selectedCategory?.name
                    onConfirm(name, parsed.minorUnits, catId, catName)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    categorySpending: List<Pair<String, Long>>,
    totalExpense: Money,
    totalIncome: Money,
    insights: List<String>,
    onBack: () -> Unit
) {
    var showAsTable by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Insights & Charts", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { showAsTable = !showAsTable }) {
                        Text(if (showAsTable) "Charts" else "Table")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Insights cards
            item {
                Text("Spending Insights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(insights) { ins ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = Color(0xFFD98E04),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = ins, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Income vs Expense Breakdown Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Income vs Expense", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(14.dp))

                        val totalFlow = (totalIncome.minorUnits + totalExpense.minorUnits).toFloat()
                        val incomeRatio = if (totalFlow > 0) totalIncome.minorUnits / totalFlow else 0.5f
                        val expenseRatio = if (totalFlow > 0) totalExpense.minorUnits / totalFlow else 0.5f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(incomeRatio.coerceAtLeast(0.01f))
                                    .fillMaxSize()
                                    .background(SemanticColors.income)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(expenseRatio.coerceAtLeast(0.01f))
                                    .fillMaxSize()
                                    .background(SemanticColors.expense)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Income: ${totalIncome.format()}", color = SemanticColors.income, fontWeight = FontWeight.SemiBold)
                            Text("Expenses: ${totalExpense.format()}", color = SemanticColors.expense, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Category Spending Bars
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Expenses by Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(14.dp))

                        if (categorySpending.isEmpty()) {
                            Text("No category expenses recorded yet.", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            val maxSpent = categorySpending.maxOf { it.second }.coerceAtLeast(1L)
                            categorySpending.forEach { (catName, spentMinor) ->
                                val pct = ((spentMinor.toDouble() / totalExpense.minorUnits.coerceAtLeast(1L)) * 100).toInt()
                                val barRatio = (spentMinor.toFloat() / maxSpent.toFloat()).coerceIn(0f, 1f)

                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(catName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("${Money(spentMinor, totalExpense.currency).format()} ($pct%)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { barRatio },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(
    goals: List<SavingsGoal>,
    currency: String,
    onBack: () -> Unit,
    onAddGoal: (name: String, targetMinor: Long, currentMinor: Long, note: String) -> Unit,
    onAddContribution: (goalId: String, amountMinor: Long, note: String) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedGoalForContribution by remember { mutableStateOf<SavingsGoal?>(null) }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var targetStr by remember { mutableStateOf("") }
        var currentStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Savings Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Goal Name") }, placeholder = { Text("e.g. New Laptop") })
                    OutlinedTextField(value = targetStr, onValueChange = { targetStr = it }, label = { Text("Target Amount ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = currentStr, onValueChange = { currentStr = it }, label = { Text("Starting Amount ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Notes (Optional)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = Money.parseString(targetStr, currency)?.minorUnits ?: 0L
                    val current = Money.parseString(currentStr, currency)?.minorUnits ?: 0L
                    if (name.isNotBlank() && target > 0) {
                        onAddGoal(name, target, current, note)
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (selectedGoalForContribution != null) {
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { selectedGoalForContribution = null },
            title = { Text("Add Contribution to ${selectedGoalForContribution?.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Contribution Amount ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (Optional)") })
                    Text("Contributions are for tracking only. No money is moved.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amount = Money.parseString(amountStr, currency)?.minorUnits ?: 0L
                    if (amount > 0) {
                        onAddContribution(selectedGoalForContribution!!.goalId, amount, note)
                        selectedGoalForContribution = null
                    }
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { selectedGoalForContribution = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Savings Goals", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Goal")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (goals.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Savings,
                        title = "No savings goals yet",
                        description = "Create your first goal to save towards a target.",
                        buttonText = "Create Goal",
                        onButtonClick = { showAddDialog = true }
                    )
                }
            } else {
                items(goals) { goal ->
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
                                Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (goal.progressPct >= 100) {
                                    Surface(color = Color(0xFFD6F5E3), shape = RoundedCornerShape(4.dp)) {
                                        Text("Goal Reached!", color = Color(0xFF1B7F4B), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${goal.currentMoney.format()} of ${goal.targetMoney.format()} · ${goal.progressPct}%", style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (goal.progressPct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = if (goal.progressPct >= 100) Color(0xFF1B7F4B) else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { selectedGoalForContribution = goal }) {
                                    Text("+ Add Contribution")
                                }
                                TextButton(onClick = { onDeleteGoal(goal.goalId) }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
