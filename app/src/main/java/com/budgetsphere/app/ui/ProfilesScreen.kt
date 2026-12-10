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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.budgetsphere.app.domain.Profile
import com.budgetsphere.app.domain.Validation
import java.util.Currency

@Composable
fun ProfilesScreen(vm: AppViewModel, onSelected: () -> Unit, hidden: Boolean) {
    val profiles by vm.profiles.collectAsState()
    val busy by vm.busy.collectAsState()
    var edit by remember(hidden) { mutableStateOf<Profile?>(null) }
    var showForm by remember(hidden) { mutableStateOf(false) }
    var delete by remember(hidden) { mutableStateOf<Profile?>(null) }
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ScreenHeader(title = "Your workspaces", action = { FilledIconButton(enabled = !busy, onClick = { edit = null; showForm = true }) { Icon(Icons.Outlined.Add, "Create profile") } }) }
        if (profiles.isEmpty()) item { EmptyState("Create your first workspace", "Choose a name and currency for your transactions.", Icons.Outlined.Person) }
        items(profiles, key = { it.id }) { profile ->
            Panel {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconTile(
                            if (hidden) Icons.Outlined.Lock else categoryIcon(profile.icon),
                            if (hidden) MaterialTheme.colorScheme.surfaceVariant else Color(profile.color).copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.onSurface,
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(if (hidden) "Private workspace" else profile.name, style = MaterialTheme.typography.titleLarge)
                            Text(if (hidden) "Unlock to view workspace details" else profile.currency, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!hidden && profile.description.isNotBlank()) {
                        Text(profile.description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                        TextButton(enabled = !hidden, onClick = { delete = profile }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                        TextButton(enabled = !hidden, onClick = { edit = profile; showForm = true }) { Text("Edit") }
                        FilledTonalButton(
                            enabled = !busy,
                            onClick = { vm.perform { vm.finance.select(profile.id); onSelected() } },
                            shape = MaterialTheme.shapes.small,
                        ) { Text("Open") }
                    }
                }
            }
        }
    }
    if (showForm) ProfileForm(edit, vm) { showForm = false }
    delete?.let { profile -> ConfirmDialog("Delete workspace?", "All transactions, categories, budgets, and receipts in this workspace will be permanently deleted.", { delete = null }, { vm.perform("Workspace deleted") { vm.finance.deleteProfile(profile.id) }; delete = null }) }
}

@Composable
private fun ProfileForm(profile: Profile?, vm: AppViewModel, dismiss: () -> Unit) {
    var name by remember { mutableStateOf(profile?.name ?: "") }
    var description by remember { mutableStateOf(profile?.description ?: "") }
    var currency by remember { mutableStateOf(profile?.currency ?: "PKR") }
    var color by remember { mutableStateOf(profile?.color ?: colorChoices.first()) }
    var icon by remember { mutableStateOf(profile?.icon ?: "Person") }
    val busy by vm.busy.collectAsState()
    var submitted by remember { mutableStateOf(false) }
    val nameError = validationError { Validation.name(name) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (profile == null) "New workspace" else "Edit workspace") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FormField("Profile name", name, { name = it }, error = if (submitted) nameError else null)
            FormField("Description (optional)", description, { description = it })
            Choice("Currency", currency, Currency.getAvailableCurrencies().filter { it.defaultFractionDigits >= 0 }.sortedBy { it.currencyCode }.map { it.currencyCode to it.currencyCode }) { currency = it }
            Choice("Icon", icon, iconNames.map { it to it }) { icon = it }
            Choice("Color", color.toString(), colorChoices.mapIndexed { i, c -> c.toString() to listOf("Emerald", "Blue", "Violet", "Amber", "Coral", "Navy")[i] }) { color = it.toLong() }
            Text("Currency cannot change once this workspace has transactions or budgets.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, confirmButton = { TextButton(enabled = !busy, onClick = { submitted = true; if (nameError == null) vm.perform { val saved = vm.finance.saveProfile(profile?.id, name, description, currency, color, icon); vm.finance.select(saved.id); dismiss() } }) { Text("Save") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}
