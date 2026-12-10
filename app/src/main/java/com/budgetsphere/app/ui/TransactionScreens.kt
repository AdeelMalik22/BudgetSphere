package com.budgetsphere.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.budgetsphere.app.data.*
import com.budgetsphere.app.domain.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun TransactionRow(
    tx: FinancialTransaction,
    category: Category?,
    hidden: Boolean,
    dateFormat: String?,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    val income = !hidden && tx.kind == "INCOME"
    ListItem(
        modifier = Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = palette.surface),
        headlineContent = {
            Text(
                if (hidden) "Private transaction" else tx.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            val categoryLabel = category?.name ?: "Uncategorized"
            val detail = when {
                hidden -> "Unlock to view details"
                dateFormat == null -> categoryLabel
                else -> {
                    val date = LocalDate.ofEpochDay(tx.date).format(DateTimeFormatter.ofPattern(dateFormat))
                    "$categoryLabel · $date"
                }
            }
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingContent = {
            IconTile(
                when {
                    hidden -> Icons.Outlined.Lock
                    income -> Icons.Outlined.SouthWest
                    else -> categoryIcon(category?.icon ?: "Category")
                },
                if (income) palette.tertiaryContainer else palette.surfaceVariant,
                if (income) palette.onTertiaryContainer else palette.onSurfaceVariant,
            )
        },
        trailingContent = {
            CompositionLocalProvider(LocalContentColor provides if (income) palette.tertiary else palette.onSurface) {
                MoneyText(if (income) tx.amount else -tx.amount, tx.currency, hidden, showPositiveSign = income)
            }
        },
    )
}

@Composable
fun TransactionsScreen(
    data: WorkspaceData,
    vm: AppViewModel,
    hidden: Boolean,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("All") }
    var sort by remember { mutableStateOf("newest") }
    var start by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1).toString()) }
    var end by remember { mutableStateOf(LocalDate.now().toString()) }
    var minimum by remember { mutableStateOf("") }
    var maximum by remember { mutableStateOf("") }
    var limit by remember { mutableIntStateOf(100) }
    var filters by remember { mutableStateOf(false) }
    val prefs by vm.preferences.collectAsState()
    val range = runCatching {
        if (period == "All") DateRange(Long.MIN_VALUE, Long.MAX_VALUE)
        else if (period == "Custom")
            DateRange(LocalDate.parse(start).toEpochDay(), LocalDate.parse(end).toEpochDay())
        else DateRange.named(period, prefs.mondayFirst)
    }
    val lower = runCatching {
        if (minimum.isBlank()) 0L else Money.parse(minimum, data.workspace.profile.currency)
    }
    val upper = runCatching {
        if (maximum.isBlank()) Long.MAX_VALUE
        else Money.parse(maximum, data.workspace.profile.currency)
    }
    val filter = if (hidden) {
        TransactionFilter(range = DateRange(Long.MIN_VALUE, Long.MAX_VALUE), limit = limit)
    } else {
        val dates = range.getOrNull()
        val low = lower.getOrNull()
        val high = upper.getOrNull()
        if (dates == null || low == null || high == null || low > high) null
        else TransactionFilter(dates, kind, category, search, low, high, sort, limit)
    }
    val scope = data.workspace.scope
    var retry by remember { mutableIntStateOf(0) }
    val load = if (filter == null) null else key(scope, filter, retry) {
        val flow = remember { vm.finance.history(scope, filter).asLoadState() }
        val state by flow.collectAsState(initial = LoadState.Loading)
        state
    }
    val rows = (load as? LoadState.Ready)?.data ?: emptyList()
    val groupByDate = !hidden && sort != "amount"
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            ScreenHeader("Transactions") {
                FilledIconButton(onClick = onAdd) { Icon(Icons.Outlined.Add, "Add transaction") }
            }
        }
        if (hidden) item { PrivacyNotice(true) }
        if (!hidden) item {
            OutlinedTextField(
                search,
                {
                    search = it
                    limit = 100
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search title or tags") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = if (search.isNotEmpty()) {
                    { IconButton(onClick = { search = ""; limit = 100 }) { Icon(Icons.Outlined.Close, "Clear search") } }
                } else null,
                shape = MaterialTheme.shapes.small,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
            )
        }
        if (!hidden) item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { FilledTonalButton(onClick = { filters = !filters }) { Icon(Icons.Outlined.FilterList, null); Spacer(Modifier.width(6.dp)); Text(if (filters) "Hide filters" else "Filter & sort") } } }
        if (!hidden && filters)
            item {
                SectionCard("Find transactions") {
                    Choice(
                        "Type",
                        kind,
                        listOf("" to "All", "EXPENSE" to "Expenses", "INCOME" to "Income"),
                        { kind = it },
                    )
                    Choice(
                        "Category",
                        category,
                        listOf("" to "All categories") + data.categories.map { it.id to it.name },
                        { category = it },
                    )
                    Choice(
                        "Period",
                        period,
                        listOf("All", "Week", "Month", "Last month", "Year", "Custom").map {
                            it to it
                        },
                        { period = it },
                    )
                    if (period == "Custom") {
                        FormField("Start date (YYYY-MM-DD)", start, { start = it })
                        FormField("End date (YYYY-MM-DD)", end, { end = it })
                    }
                    FormField(
                        "Minimum amount (optional)",
                        minimum,
                        { minimum = it },
                        numeric = true,
                    )
                    FormField(
                        "Maximum amount (optional)",
                        maximum,
                        { maximum = it },
                        numeric = true,
                    )
                    Choice(
                        "Sort",
                        sort,
                        listOf(
                            "newest" to "Newest first",
                            "oldest" to "Oldest first",
                            "amount" to "Largest amount",
                        ),
                        { sort = it },
                    )
                }
            }
        if (filter == null)
            item { Text("Check date and amount ranges.", color = MaterialTheme.colorScheme.error) }
        else if (load == LoadState.Loading)
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        else if (load == LoadState.Failed)
            item {
                Text("History could not be loaded. Check storage and retry.")
                TextButton(onClick = { retry++ }) { Text("Retry") }
            }
        else if (rows.isEmpty())
            item {
                EmptyState(
                    "No matching transactions",
                    "Add your first transaction or adjust the filters.",
                )
            }
        var previousDate: Long? = null
        rows.forEach { tx ->
            if (groupByDate && previousDate != tx.date)
                item(key = "date-${tx.date}-${tx.id}") {
                    Text(LocalDate.ofEpochDay(tx.date).format(DateTimeFormatter.ofPattern(prefs.dateFormat)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
                }
            item(key = tx.id) {
                TransactionRow(
                    tx,
                    data.categories.find { it.id == tx.categoryId },
                    hidden,
                    prefs.dateFormat.takeUnless { groupByDate },
                    { onOpen(tx.id) },
                )
            }
            previousDate = tx.date
        }
        if (rows.size >= limit) item { TextButton(onClick = { limit += 100 }, modifier = Modifier.fillMaxWidth()) { Text("Load more") } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionForm(
    data: WorkspaceData,
    vm: AppViewModel,
    original: FinancialTransaction?,
    initialKind: String,
    onSaved: (String) -> Unit,
) {
    val scope = data.workspace.scope
    var title by rememberSaveable { mutableStateOf(original?.title ?: "") }
    var amount by rememberSaveable {
        mutableStateOf(original?.let { Money.decimal(it.amount, it.currency) } ?: "")
    }
    var kind by rememberSaveable { mutableStateOf(original?.kind ?: initialKind) }
    var category by rememberSaveable { mutableStateOf(original?.categoryId ?: "") }
    var date by rememberSaveable {
        mutableStateOf(
            original?.let { LocalDate.ofEpochDay(it.date).toString() } ?: LocalDate.now().toString()
        )
    }
    var description by rememberSaveable { mutableStateOf(original?.description ?: "") }
    var notes by rememberSaveable { mutableStateOf(original?.notes ?: "") }
    var payment by rememberSaveable { mutableStateOf(original?.payment ?: "") }
    var tags by rememberSaveable { mutableStateOf(original?.tags ?: "") }
    var picker by rememberSaveable { mutableStateOf(false) }
    val busy by vm.busy.collectAsState()
    val hidden by vm.hidden.collectAsState()
    var submitted by remember { mutableStateOf(false) }
    val titleError = validationError { Validation.name(title) }
    val amountError = validationError { Money.parse(amount, data.workspace.profile.currency) }
    val categoryError =
        if (data.categories.any { it.id == category && it.kind == kind }) null
        else "Choose a category"
    if (hidden) {
        Box(Modifier.padding(20.dp)) {
            EmptyState(
                "Unlock financial information",
                "Use the lock in the toolbar to enter or edit amounts.",
                Icons.Outlined.Lock,
            )
        }
        return
    }
    val listState = rememberLazyListState()
    val formScope = rememberCoroutineScope()
    val preferences by vm.preferences.collectAsState()
    Column(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { ScreenHeader(if (original == null) "New transaction" else "Edit transaction") }
            item {
                Choice("Type", kind, listOf("EXPENSE" to "Expense", "INCOME" to "Income")) {
                    kind = it
                    category = ""
                }
            }
            item {
                FormField(
                    if (kind == "INCOME") "Income source" else "Expense title",
                    title,
                    { title = it },
                    error = if (submitted) titleError else null,
                )
            }
            item {
                FormField(
                    "Amount (${data.workspace.profile.currency})",
                    amount,
                    { amount = it },
                    numeric = true,
                    error = if (submitted) amountError else null,
                )
            }
            item {
                Choice(
                    "Category",
                    category,
                    data.categories.filter { it.kind == kind }.map { it.id to it.name },
                    { category = it },
                )
                if (submitted && categoryError != null) {
                    Text(categoryError, color = MaterialTheme.colorScheme.error)
                }
            }
            item {
                OutlinedButton(
                    onClick = { picker = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Icon(Icons.Outlined.CalendarMonth, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date", Modifier.weight(1f))
                    Text(LocalDate.parse(date).format(DateTimeFormatter.ofPattern(preferences.dateFormat)))
                }
            }
            item { SectionHeader("Optional details") }
            item { FormField("Description", description, { description = it }, multiline = true) }
            item { FormField("Notes", notes, { notes = it }, multiline = true) }
            item { FormField("Payment method", payment, { payment = it }) }
            item { FormField("Tags (comma-separated)", tags, { tags = it }) }
            item {
                Text(
                    "You can add receipts after saving.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Button(
                    enabled = !busy,
                    onClick = {
                        submitted = true
                        if (listOf(titleError, amountError, categoryError).all { it == null }) {
                            vm.perform("Transaction saved") {
                                val id = vm.finance.saveTransaction(
                                    scope,
                                    original,
                                    title,
                                    amount,
                                    kind,
                                    category,
                                    LocalDate.parse(date),
                                    description,
                                    notes,
                                    payment,
                                    tags,
                                )
                                onSaved(id)
                            }
                        } else {
                            val index = when {
                                titleError != null -> 2
                                amountError != null -> 3
                                else -> 4
                            }
                            formScope.launch { listState.animateScrollToItem(index) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(if (busy) "Saving…" else "Save transaction")
                }
            }
        }
    }
    if (picker) {
        val state =
            rememberDatePickerState(
                initialSelectedDateMillis = LocalDate.parse(date).toEpochDay() * 86400000L,
                yearRange = 1900..2200,
            )
        DatePickerDialog(
            onDismissRequest = { picker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            date = LocalDate.ofEpochDay(it / 86400000L).toString()
                        }
                        picker = false
                    }
                ) {
                    Text("Choose")
                }
            },
            dismissButton = { TextButton(onClick = { picker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state)
        }
    }
}

@Composable
fun TransactionDetails(
    data: WorkspaceData,
    tx: FinancialTransaction,
    vm: AppViewModel,
    hidden: Boolean,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    receipts: @Composable () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    val preferences by vm.preferences.collectAsState()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader(if (hidden) "Private transaction" else tx.title)
        }
        item {
            Panel {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        if (hidden) "Amount" else if (tx.kind == "INCOME") "Income" else "Expense",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MoneyText(tx.amount, tx.currency, hidden, large = true)
                }
            }
        }
        item {
            SectionCard("Details") {
                if (!hidden) {
                    val category = data.categories.find { it.id == tx.categoryId }?.name
                    Text(category ?: "Uncategorized", style = MaterialTheme.typography.titleMedium)
                    Text(
                        LocalDate.ofEpochDay(tx.date).format(DateTimeFormatter.ofPattern(preferences.dateFormat)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (tx.description.isNotBlank()) Text(tx.description)
                    if (tx.notes.isNotBlank()) Text(tx.notes)
                    if (tx.payment.isNotBlank()) Text("Paid via ${tx.payment}")
                    if (tx.tags.isNotBlank()) Text(tx.tags)
                } else Text("Unlock to view transaction details.")
            }
        }
        item {
            Row {
                OutlinedButton(onClick = onEdit, enabled = !hidden) { Text("Edit") }
                Spacer(Modifier.width(12.dp))
                TextButton(onClick = { confirm = true }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        item { receipts() }
    }
    if (confirm)
        ConfirmDialog(
            "Delete transaction?",
            "This permanently deletes the transaction and its receipt references.",
            { confirm = false },
            {
                vm.perform("Transaction deleted") {
                    vm.finance.deleteTransaction(data.workspace.scope, tx.id)
                    onDeleted()
                }
                confirm = false
            },
        )
}
