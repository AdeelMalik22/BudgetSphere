package com.budgetsphere.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.budgetsphere.app.domain.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberFinancialReport(
    ledger: Ledger,
    range: DateRange,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): FinancialReport? = key(ledger, range, dispatcher) {
    val report by produceState<FinancialReport?>(null) {
        value = withContext(dispatcher) { ledger.report(range) }
    }
    report
}

@Composable
fun Dashboard(
    data: WorkspaceData,
    vm: AppViewModel,
    hidden: Boolean,
    onAdd: (String) -> Unit,
    onOpen: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onTogglePrivacy: () -> Unit,
) {
    val currency = data.workspace.profile.currency
    val prefs by vm.preferences.collectAsState()
    val today = LocalDate.now()
    val month = YearMonth.from(today)
    var period by remember { mutableStateOf("Month") }
    var start by remember { mutableStateOf(today.withDayOfMonth(1).toString()) }
    var end by remember { mutableStateOf(today.toString()) }
    val range = runCatching {
        if (period == "Custom") DateRange(LocalDate.parse(start).toEpochDay(), LocalDate.parse(end).toEpochDay())
        else DateRange.named(period, prefs.mondayFirst, today)
    }.getOrNull()
    val report = if (!hidden && range != null) rememberFinancialReport(data.ledger, range) else null
    val spent = data.ledger.spending(month)
    val overall = data.budgets.find { it.month == month.toString() && it.categoryId == null }
    val recent = data.transactions.asSequence()
        .filter { hidden || (range != null && it.date in range) }.take(5).toList()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { ScreenHeader("Overview", today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))) }
        item { BalanceHero(data.ledger.total, currency, hidden, onTogglePrivacy) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onAdd("EXPENSE") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Expense")
                }
                OutlinedButton(
                    onClick = { onAdd("INCOME") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Outlined.SouthWest, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Income")
                }
            }
        }
        if (hidden) item { PrivacyNotice(true) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Recent transactions") {
                    TextButton(onClick = { onNavigate("Transactions") }) { Text("View all") }
                }
                if (recent.isEmpty()) {
                    if (data.transactions.isEmpty()) {
                        EmptyState("No transactions yet", "Add an expense or income to start tracking your balance.")
                    } else {
                        EmptyState("No transactions in this period", "Choose another period to see more activity.")
                    }
                } else {
                    Panel {
                        Column {
                            recent.forEachIndexed { index, tx ->
                                if (index > 0) HorizontalDivider(
                                    Modifier.padding(start = 62.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                                TransactionRow(
                                    tx, data.categories.find { it.id == tx.categoryId }, hidden, prefs.dateFormat,
                                    { onOpen(tx.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            SectionCard("Monthly budget") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Spent this month", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(spent, currency, hidden)
                    }
                    TextButton(onClick = { onNavigate("Budgets") }) { Text("Manage") }
                }
                if (overall != null) {
                    if (!hidden) {
                        val over = spent > overall.amount
                        LinearProgressIndicator(
                            progress = { (spent.toDouble() / overall.amount).coerceIn(0.0, 1.0).toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                        )
                        Text(
                            if (over) "Over monthly limit" else "Within monthly limit",
                            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Monthly limit", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        MoneyText(overall.amount, currency, hidden)
                    }
                } else {
                    Text("Set a monthly limit to track your spending.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard("Activity summary") {
                if (!hidden) {
                    PeriodSelector(period) { period = it }
                    if (period == "Custom") {
                        DateRangeFields(start, end, { start = it }, { end = it })
                    }
                }
                if (hidden || report != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Income", report?.totals?.income ?: 0, currency, hidden, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                        MetricTile("Expenses", report?.totals?.expense ?: 0, currency, hidden, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                    }
                } else if (range != null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    Text("Enter a valid date range.", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        item {
            SectionCard("Spending by category") {
                if (hidden || range != null) CategoryChart(data, report, hidden)
                else Text("Choose a valid date range.")
                TextButton(onClick = { onNavigate("Analytics") }) { Text("View analytics") }
            }
        }
    }
}

@Composable
private fun BalanceHero(totals: Totals, currency: String, hidden: Boolean, onTogglePrivacy: () -> Unit) {
    val muted = Color(0xFFCDD8F5)
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Navy,
        contentColor = Color.White,
    ) {
        Box(Modifier.background(Brush.horizontalGradient(listOf(Navy, Color(0xFF253D78))))) {
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.92f, size.height * 0.15f)
                for (fraction in listOf(0.16f, 0.25f, 0.34f)) {
                    drawCircle(
                        Color.White.copy(alpha = 0.10f),
                        radius = size.width * fraction,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Total balance", color = muted, style = MaterialTheme.typography.labelLarge)
                        MoneyText(totals.balance, currency, hidden, large = true)
                    }
                    IconButton(onClick = onTogglePrivacy) {
                        Icon(
                            if (hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            if (hidden) "Show available balance" else "Hide available balance",
                            tint = muted,
                        )
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.20f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BalanceMetric("Income", totals.income, currency, hidden, Color(0xFF92E7C7), Icons.Outlined.SouthWest, Modifier.weight(1f))
                    BalanceMetric("Expenses", totals.expense, currency, hidden, muted, Icons.Outlined.NorthEast, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BalanceMetric(
    label: String, amount: Long, currency: String, hidden: Boolean,
    color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
            Text(label, color = color, style = MaterialTheme.typography.labelMedium)
        }
        MoneyText(amount, currency, hidden)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodSelector(selected: String, onSelected: (String) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (option in listOf("Today", "Week", "Month", "Last month", "Year", "Custom")) {
            FilterChip(
                selected = option == selected,
                onClick = { onSelected(option) },
                label = { Text(option, style = MaterialTheme.typography.labelMedium) },
            )
        }
    }
}

@Composable
private fun DateRangeFields(start: String, end: String, onStart: (String) -> Unit, onEnd: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormField("Start (YYYY-MM-DD)", start, onStart, modifier = Modifier.weight(1f))
        FormField("End (YYYY-MM-DD)", end, onEnd, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CategoryChart(data: WorkspaceData, report: FinancialReport?, hidden: Boolean) {
    if (hidden) { Text("••••••", style = MaterialTheme.typography.headlineMedium); Text("Chart hidden for privacy", color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    if (report == null) { CircularProgressIndicator(); return }
    val groups = report.categories.toList().sortedByDescending { it.second }
    if (groups.isEmpty()) { Text("No expenses in this period.", color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    val max = groups.maxOf { it.second }.toDouble()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        groups.take(5).forEach { (id, amount) ->
            val category = data.categories.find { it.id == id }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    IconTile(categoryIcon(category?.icon ?: "Category"), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text(category?.name ?: "Category", Modifier.weight(1f))
                    MoneyText(amount, data.workspace.profile.currency, false)
                }
                LinearProgressIndicator(
                    progress = { (amount / max).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(category?.color ?: 0xFF3156C7),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
    }
}

@Composable
fun AnalyticsScreen(data: WorkspaceData, vm: AppViewModel, hidden: Boolean) {
    var period by remember { mutableStateOf("Month") }
    var start by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1).toString()) }
    var end by remember { mutableStateOf(LocalDate.now().toString()) }
    val prefs by vm.preferences.collectAsState()
    val currency = data.workspace.profile.currency
    val range = runCatching { if (period == "Custom") DateRange(LocalDate.parse(start).toEpochDay(), LocalDate.parse(end).toEpochDay()) else DateRange.named(period, prefs.mondayFirst) }.getOrNull()
    val report = if (!hidden && range != null) rememberFinancialReport(data.ledger, range) else null
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(20.dp, 18.dp, 20.dp, 36.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { ScreenHeader("Analytics") }
        item { PeriodSelector(period) { period = it } }
        if (period == "Custom") item { DateRangeFields(start, end, { start = it }, { end = it }) }
        if (range == null) item { Text("Enter a valid date range.", color = MaterialTheme.colorScheme.error) }
        else {
            item {
                SectionCard("Income vs expenses") {
                    if (hidden || report != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Income", report?.totals?.income ?: 0, currency, hidden, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                            MetricTile("Expenses", report?.totals?.expense ?: 0, currency, hidden, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                        }
                    } else CircularProgressIndicator()
                }
            }
            item { SectionCard("Category distribution") { CategoryChart(data, report, hidden) } }
            item { SectionCard("Monthly trend") { TrendChart(report, range, currency, hidden) } }
            item {
                SectionCard("Budget vs actual") {
                    val month = YearMonth.now().toString()
                    data.budgets.filter { it.month == month }.forEach { budget ->
                        val spent = data.ledger.spending(YearMonth.parse(budget.month), budget.categoryId)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(if (hidden) "Private budget" else budget.categoryId?.let { id -> data.categories.find { it.id == id }?.name } ?: "Overall budget")
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Budget", color = MaterialTheme.colorScheme.onSurfaceVariant); MoneyText(budget.amount, currency, hidden) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Actual", color = MaterialTheme.colorScheme.onSurfaceVariant); MoneyText(spent, currency, hidden) }
                        }
                    }
                    if (data.budgets.none { it.month == month }) Text("No budgets set for this month.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TrendChart(report: FinancialReport?, range: DateRange, currency: String, hidden: Boolean) {
    if (hidden) { Text("••••••", style = MaterialTheme.typography.headlineMedium); Text("Chart hidden for privacy"); return }
    if (report == null) { CircularProgressIndicator(); return }
    val firstMonth = YearMonth.from(LocalDate.ofEpochDay(range.start))
    val lastMonth = YearMonth.from(LocalDate.ofEpochDay(range.end))
    val count = minOf(12L, java.time.temporal.ChronoUnit.MONTHS.between(firstMonth, lastMonth) + 1).toInt()
    val months = (count - 1 downTo 0).map { lastMonth.minusMonths(it.toLong()) }
    val values = months.map { report.months[it] ?: 0L }
    val chartColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        val max = values.maxOrNull()?.coerceAtLeast(1)?.toDouble() ?: 1.0
        val columnWidth = size.width / months.size
        val barWidth = minOf(columnWidth * 0.60f, 32.dp.toPx())
        for (step in 0..4) {
            val y = size.height * step / 4f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        values.forEachIndexed { index, value ->
            if (value > 0) {
                val height = (value / max * size.height).toFloat()
                drawRoundRect(
                    color = chartColor,
                    topLeft = Offset(columnWidth * (index + 0.5f) - barWidth / 2, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
        }
    }
    val dateFormat = DateTimeFormatter.ofPattern("MMM uuuu")
    months.forEachIndexed { index, month ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(month.format(dateFormat), style = MaterialTheme.typography.labelMedium)
            MoneyText(values[index], currency, false)
        }
    }
}
