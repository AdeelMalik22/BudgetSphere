package com.budgetsphere.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.budgetsphere.app.R
import com.budgetsphere.app.domain.Money

fun categoryIcon(name: String): ImageVector = when (name) {
    "Person" -> Icons.Outlined.Person
    "Home" -> Icons.Outlined.Home
    "Work" -> Icons.Outlined.Work
    "Travel" -> Icons.Outlined.Flight
    "Food" -> Icons.Outlined.Restaurant
    "Shopping" -> Icons.Outlined.ShoppingBag
    "Transport" -> Icons.Outlined.DirectionsBus
    "Income" -> Icons.Outlined.SouthWest
    else -> Icons.Outlined.Category
}

val iconNames = listOf("Person", "Home", "Work", "Travel", "Food", "Shopping", "Transport", "Income", "Category")
val colorChoices = listOf(0xFF1F9D78, 0xFF4169C5, 0xFF7668D6, 0xFFCC843B, 0xFFE56B58, 0xFF18233A)

@Composable
fun BrandMark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).clip(MaterialTheme.shapes.small).background(Navy),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.ic_sphere), null, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(12.dp))
        Text("BudgetSphere", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        action?.invoke()
    }
}

@Composable
fun SectionHeader(title: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
        action?.invoke()
    }
}

@Composable
fun MoneyText(
    amount: Long,
    currency: String,
    hidden: Boolean,
    large: Boolean = false,
    showPositiveSign: Boolean = false,
) {
    val text = if (hidden) "••••••"
        else if (showPositiveSign && amount > 0) "+" + Money.format(amount, currency)
        else Money.format(amount, currency)
    Text(
        text,
        style = if (large) MaterialTheme.typography.displayLarge
            else MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        modifier = if (hidden) Modifier.semantics { contentDescription = "Amount hidden" } else Modifier,
    )
}

@Composable
fun FormField(label: String, value: String, onChange: (String) -> Unit, password: Boolean = false, numeric: Boolean = false, pin: Boolean = false, multiline: Boolean = false, error: String? = null, modifier: Modifier = Modifier, passwordVisible: Boolean = false, onPasswordVisibilityChange: (() -> Unit)? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = .72f),
        ),
        singleLine = !multiline,
        minLines = if (multiline) 3 else 1,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (pin || (password && !passwordVisible)) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password && onPasswordVisibilityChange != null) {
            {
                IconButton(onClick = onPasswordVisibilityChange) {
                    Icon(
                        if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    )
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (pin) KeyboardType.NumberPassword else if (password) KeyboardType.Password else if (numeric) KeyboardType.Decimal else KeyboardType.Text,
            autoCorrectEnabled = !password && !pin,
        ),
    )
}

@Composable
fun Choice(label: String, value: String, options: List<Pair<String, String>>, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp)) {
                Text(options.find { it.first == value }?.second ?: "Choose $label", modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, contentDescription = "Choose $label")
            }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, text) ->
                    DropdownMenuItem(text = { Text(text) }, leadingIcon = { if (key == value) Icon(Icons.Outlined.Check, null) }, onClick = { onChange(key); expanded = false })
                }
            }
        }
    }
}

@Composable
fun Panel(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Panel {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
fun MetricTile(label: String, amount: Long, currency: String, hidden: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
        MoneyText(amount, currency, hidden)
    }
}

@Composable
fun IconTile(icon: ImageVector, color: Color, tint: Color) {
    Box(
        Modifier.size(40.dp).clip(MaterialTheme.shapes.small).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun EmptyState(title: String, body: String, icon: ImageVector = Icons.Outlined.Inbox) {
    Panel {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(icon, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun PrivacyNotice(hidden: Boolean) {
    if (hidden) Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.secondaryContainer).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.secondary)
        Text("Unlock to view financial details", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ConfirmDialog(title: String, body: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, shape = MaterialTheme.shapes.large, title = { Text(title) }, text = { Text(body) }, confirmButton = { TextButton(onClick = onConfirm) { Text("Delete", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

fun validationError(check: () -> Any?): String? = try { check(); null } catch (e: Exception) { e.message ?: "Check this value" }
