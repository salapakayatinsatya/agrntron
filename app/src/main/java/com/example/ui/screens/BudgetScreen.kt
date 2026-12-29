package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActionState
import com.example.data.BudgetExpense
import com.example.data.DataUiState
import com.example.data.ExpenseCategory
import com.example.data.TripPlan
import com.example.ui.components.formatInr
import com.example.ui.theme.CategoryCulture
import com.example.ui.theme.CategoryFood
import com.example.ui.theme.CategoryOther
import com.example.ui.theme.CategorySports
import com.example.ui.theme.CategoryStay
import com.example.ui.theme.CategoryTransport

private fun categoryColor(cat: ExpenseCategory): Color = when (cat) {
    ExpenseCategory.STAY -> CategoryStay
    ExpenseCategory.TRANSPORT -> CategoryTransport
    ExpenseCategory.FOOD -> CategoryFood
    ExpenseCategory.SPORTS -> CategorySports
    ExpenseCategory.CULTURE -> CategoryCulture
    ExpenseCategory.OTHER -> CategoryOther
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    tripsState: DataUiState<List<TripPlan>>,
    expensesState: DataUiState<List<BudgetExpense>>,
    budgetAdvice: String,
    budgetAdviceState: ActionState,
    showAddSheet: Boolean,
    onShowAddSheetChange: (Boolean) -> Unit,
    onAddExpense: (String, String, ExpenseCategory, Int, String?) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onAskBudgetCoach: (Int, List<BudgetExpense>) -> Unit,
    onSpeakAdvice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val trips = (tripsState as? DataUiState.Success)?.data.orEmpty()
    val allExpenses = (expensesState as? DataUiState.Success)?.data.orEmpty()
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    val filteredExpenses = remember(allExpenses, selectedCategory) {
        if (selectedCategory == null) allExpenses
        else allExpenses.filter { it.categoryEnum() == selectedCategory }
    }

    val totalBudget = trips.sumOf { it.budgetLimitInr }.takeIf { it > 0 } ?: 15000
    val totalSpent = allExpenses.sumOf { it.amountInr }
    val remaining = (totalBudget - totalSpent).coerceAtLeast(0)
    val utilization = (totalSpent.toFloat() / totalBudget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text("INR Budget Planner", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Track youth stays, rail, food, sports gear & cultural entry",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Donut Chart & Utilization Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            BudgetDonutChart(
                                expenses = allExpenses,
                                totalBudget = totalBudget,
                                modifier = Modifier.size(116.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Total Logged Spend",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatInr(totalSpent),
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Text(
                                    text = if (totalSpent > totalBudget) {
                                        "Over target by ${formatInr(totalSpent - totalBudget)}"
                                    } else {
                                        "${formatInr(remaining)} remaining of ${formatInr(totalBudget)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (totalSpent > totalBudget) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    }
                                )
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { utilization },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }

                        if (allExpenses.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            val totalsByCat = allExpenses
                                .groupBy { it.categoryEnum() }
                                .mapValues { (_, list) -> list.sumOf { it.amountInr } }
                                .entries
                                .sortedByDescending { it.value }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                totalsByCat.take(3).forEach { (cat, sum) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(categoryColor(cat))
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatInr(sum),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Separated Budget Allocation per Category
            item {
                val allocations = listOf(
                    Triple(ExpenseCategory.STAY, "Hotels & Stay", 0.28f),
                    Triple(ExpenseCategory.TRANSPORT, "Transport & Rail", 0.24f),
                    Triple(ExpenseCategory.FOOD, "Food & Restaurants", 0.20f),
                    Triple(ExpenseCategory.SPORTS, "Sports & Trails", 0.16f),
                    Triple(ExpenseCategory.CULTURE, "Culture & Entry", 0.12f)
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Separated Budget Split",
                        style = MaterialTheme.typography.titleLarge
                    )
                    allocations.forEach { (cat, label, share) ->
                        val allocated = (totalBudget * share).toInt().coerceAtLeast(1)
                        val spent = allExpenses.filter { it.categoryEnum() == cat }.sumOf { it.amountInr }
                        val progress = (spent.toFloat() / allocated.toFloat()).coerceIn(0f, 1f)
                        val over = spent > allocated
                        val catColor = categoryColor(cat)
                        Card(
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedCategory == cat) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_split_${cat.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(catColor)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "$label (${(share * 100).toInt()}%)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Text(
                                        text = "${formatInr(spent)} / ${formatInr(allocated)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = if (over) MaterialTheme.colorScheme.error else catColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = if (over) {
                                        "Over allocation by ${formatInr(spent - allocated)}"
                                    } else {
                                        "${formatInr(allocated - spent)} remaining in this budget"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // AI Budget Coach Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Outlined.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "AI Budget Coach",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (budgetAdvice.isNotBlank()) {
                                IconButton(
                                    onClick = { onSpeakAdvice(budgetAdvice) },
                                    modifier = Modifier.testTag("speak_budget_advice_button")
                                ) {
                                    Icon(
                                        Icons.Filled.PlayArrow,
                                        contentDescription = "Listen to budget advice",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        if (budgetAdvice.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = budgetAdvice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        } else if (budgetAdviceState is ActionState.Error) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = budgetAdviceState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Get spoken cost-saving tips tailored to your INR spending and youth hostel/rail concessions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onAskBudgetCoach(totalBudget, allExpenses) },
                            enabled = budgetAdviceState !is ActionState.Working,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("analyze_budget_button")
                        ) {
                            if (budgetAdviceState is ActionState.Working) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Analyzing...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Analyze & Narrate Tips")
                            }
                        }
                    }
                }
            }

            // Youth Discounts Reference
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Smart Youth Travel Tips in India",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            "• Book YHAI youth hostels for affordable dorms near trekking bases.\n" +
                                "• Carry a valid student ID for museum & heritage discounts.\n" +
                                "• Split sports gear rentals across student groups at Rishikesh & Ladakh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${allExpenses.size})") }
                        )
                    }
                    items(ExpenseCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            when (expensesState) {
                is DataUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is DataUiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                expensesState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                is DataUiState.Success -> {
                    if (filteredExpenses.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text("No expenses logged", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Tap Add Expense to track travel costs in INR.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredExpenses, key = { it.id }) { expense ->
                            ExpenseRowCard(
                                expense = expense,
                                onDelete = { onDeleteExpense(expense.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onShowAddSheetChange(false) },
            sheetState = sheetState
        ) {
            AddExpenseSheetContent(
                trips = trips,
                onCancel = { onShowAddSheetChange(false) },
                onSubmit = { tripId, title, category, amount, note ->
                    onAddExpense(tripId, title, category, amount, note)
                    onShowAddSheetChange(false)
                }
            )
        }
    }
}

@Composable
private fun BudgetDonutChart(
    expenses: List<BudgetExpense>,
    totalBudget: Int,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val slices = remember(expenses) {
        expenses.groupBy { it.categoryEnum() }
            .map { (cat, list) -> cat to list.sumOf { it.amountInr }.toFloat() }
            .filter { it.second > 0f }
    }
    val totalSpend = slices.sumOf { it.second.toDouble() }.toFloat()
    val pct = ((totalSpend / totalBudget.coerceAtLeast(1).toFloat()) * 100).toInt().coerceIn(0, 999)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            if (totalSpend > 0f) {
                var startAngle = -90f
                val denom = maxOf(totalSpend, totalBudget.toFloat())
                slices.forEach { (cat, value) ->
                    val sweep = (value / denom) * 360f
                    drawArc(
                        color = categoryColor(cat),
                        startAngle = startAngle,
                        sweepAngle = sweep.coerceAtLeast(4f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "used",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExpenseRowCard(
    expense: BudgetExpense,
    onDelete: () -> Unit
) {
    val cat = expense.categoryEnum()
    val color = categoryColor(cat)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(cat.label)
                        if (!expense.note.isNullOrBlank()) {
                            append(" • ")
                            append(expense.note)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatInr(expense.amountInr),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_expense_${expense.id}")
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete expense",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddExpenseSheetContent(
    trips: List<TripPlan>,
    onCancel: () -> Unit,
    onSubmit: (String, String, ExpenseCategory, Int, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.STAY) }
    var tripId by remember { mutableStateOf(trips.firstOrNull()?.id.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Log INR Expense", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("What did you spend on?") },
            placeholder = { Text("e.g. YHAI Hostel, Rafting Pass, Rail Ticket") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_title_input")
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { input -> amountText = input.filter { it.isDigit() }.take(7) },
            label = { Text("Amount (₹)") },
            prefix = { Text("₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_amount_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Category", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExpenseCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("expense_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        if (trips.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Link to Trip", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = tripId.isEmpty(),
                            onClick = { tripId = "" },
                            label = { Text("General") }
                        )
                    }
                    items(trips) { trip ->
                        FilterChip(
                            selected = tripId == trip.id,
                            onClick = { tripId = trip.id },
                            label = { Text(trip.title.take(18)) }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            val parsedAmount = amountText.toIntOrNull() ?: 0
            Button(
                onClick = { onSubmit(tripId, title, category, parsedAmount, note) },
                enabled = title.isNotBlank() && parsedAmount > 0,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(2f)
                    .testTag("save_expense_submit_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Expense")
            }
        }
    }
}
