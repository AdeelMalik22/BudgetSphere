package com.budgetsphere.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.budgetsphere.app.data.*
import com.budgetsphere.app.domain.*
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun BudgetsScreen(data: WorkspaceData, vm: AppViewModel, hidden: Boolean) {
    var form by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<Budget?>(null) }
    var delete by remember { mutableStateOf<Budget?>(null) }
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(20.dp, 18.dp, 20.dp, 36.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            ScreenHeader("Budgets") {
                Button(
                    enabled = !hidden,
                    onClick = { edit = null; form = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create budget")
                }
            }
        }
        if (hidden) item { PrivacyNotice(true) }
        if (data.budgets.isEmpty()) item { EmptyState("No budgets yet", "Create an overall monthly limit or a limit for a category.", Icons.Outlined.AccountBalanceWallet) }
        items(data.budgets, key = { it.id }) { budget ->
            val month = YearMonth.parse(budget.month)
            val spent = data.ledger.spending(month, budget.categoryId)
            val category = budget.categoryId?.let { id -> data.categories.find { it.id == id } }
            Panel {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        IconTile(if (hidden) Icons.Outlined.Lock else categoryIcon(category?.icon ?: "Home"), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(if (hidden) "Private budget" else category?.name ?: "Overall monthly budget", style = MaterialTheme.typography.titleMedium)
                            Text(if (hidden) "Private month" else month.format(DateTimeFormatter.ofPattern("MMMM uuuu")), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!hidden) Text(if (spent > budget.amount) "Over limit" else "On track", style = MaterialTheme.typography.labelMedium, color = if (spent > budget.amount) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { Text("Spent", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); MoneyText(spent, data.workspace.profile.currency, hidden) }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) { Text("Limit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); MoneyText(budget.amount, data.workspace.profile.currency, hidden) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Remaining", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(remaining(budget.amount, spent), data.workspace.profile.currency, hidden)
                    }
                    if (!hidden) {
                        LinearProgressIndicator(
                            progress = { (spent.toDouble() / budget.amount).coerceIn(0.0, 1.0).toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (spent > budget.amount) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(enabled = !hidden, onClick = { edit = budget; form = true }) { Text("Edit") }
                        TextButton(onClick = { delete = budget }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
    if (form) BudgetForm(data, vm, edit) { form = false }
    delete?.let { budget ->
        ConfirmDialog("Delete budget?", "Transactions will be kept.", { delete = null }, { vm.perform("Budget deleted") { vm.finance.deleteBudget(data.workspace.scope, budget.id) }; delete = null })
    }
}

@Composable
private fun BudgetForm(data: WorkspaceData, vm: AppViewModel, original: Budget?, dismiss: () -> Unit) {
    var category by remember { mutableStateOf(original?.categoryId ?: "") }
    var month by remember { mutableStateOf(original?.month ?: YearMonth.now().toString()) }
    var amount by remember { mutableStateOf(original?.let { Money.decimal(it.amount, data.workspace.profile.currency) } ?: "") }
    val hidden by vm.hidden.collectAsState()
    val busy by vm.busy.collectAsState()
    var submitted by remember { mutableStateOf(false) }
    val amountError = validationError { Money.parse(amount, data.workspace.profile.currency) }
    val monthError = validationError { require(runCatching { YearMonth.parse(month).year in 1900..2200 }.getOrDefault(false)) { "Use YYYY-MM with a year between 1900 and 2200" } }
    if (hidden) { LaunchedEffect(Unit) { dismiss() }; return }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (original == null) "New budget" else "Edit budget") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Choice("Category", category, listOf("" to "Overall monthly budget") + data.categories.filter { it.kind == "EXPENSE" }.map { it.id to it.name }) { category = it }
            FormField("Month (YYYY-MM)", month, { month = it }, error = if (submitted) monthError else null)
            FormField("Amount (${data.workspace.profile.currency})", amount, { amount = it }, numeric = true, error = if (submitted) amountError else null)
        } },
        confirmButton = { TextButton(enabled = !busy, onClick = { submitted = true; if (amountError == null && monthError == null) vm.perform("Budget saved") { vm.finance.saveBudget(data.workspace.scope, original?.id, category.ifBlank { null }, month, amount); dismiss() } }) { Text("Save") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}
