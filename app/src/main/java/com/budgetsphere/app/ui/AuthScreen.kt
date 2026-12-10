package com.budgetsphere.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.budgetsphere.app.core.Biometrics
import com.budgetsphere.app.domain.Validation

@Composable
fun AuthScreen(vm: AppViewModel, biometrics: Biometrics) {
    var signup by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var biometricAccount by remember { mutableStateOf<com.budgetsphere.app.domain.LocalAccount?>(null) }
    val busy by vm.busy.collectAsState()
    var submitted by remember { mutableStateOf(false) }
    val validIdentifier = runCatching { Validation.identifier(identifier) }.getOrNull()
    val biometricAvailability = remember(biometricAccount) { biometrics.availability() }
    LaunchedEffect(validIdentifier, signup) {
        biometricAccount =
            if (!signup && validIdentifier != null)
                vm.accounts.biometricAccount(validIdentifier)
            else null
    }
    val nameError = if (signup) validationError { Validation.name(name) } else null
    val identifierError = validationError { Validation.identifier(identifier) }
    val passwordError = validationError { if (signup) Validation.password(password) else require(password.isNotEmpty()) { "Enter your password" } }
    val confirmError = if (signup) validationError { require(password == confirm) { "Passwords do not match" } } else null
    Box(
        Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 460.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            BrandMark()
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ScreenHeader(
                title = if (signup) "Set up your account" else "Sign in",
                subtitle = if (signup) "Your account and records are stored on this device." else null,
            )
            Panel {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (signup) FormField("Full name", name, { name = it }, error = if (submitted) nameError else null)
                    FormField("Username or email", identifier, { identifier = it }, error = if (submitted) identifierError else null)
                    FormField("Password", password, { password = it }, password = true, error = if (submitted) passwordError else null, passwordVisible = showPassword, onPasswordVisibilityChange = { showPassword = !showPassword })
                    if (signup) {
                        FormField("Confirm password", confirm, { confirm = it }, password = true, error = if (submitted) confirmError else null, passwordVisible = showConfirm, onPasswordVisibilityChange = { showConfirm = !showConfirm })
                        Text("Use at least 12 characters.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        enabled = !busy,
                        onClick = {
                            submitted = true
                            if (listOf(nameError, identifierError, passwordError, confirmError).all { it == null }) {
                                if (signup) vm.signup(name, identifier, password, confirm) else vm.login(identifier, password)
                                password = ""
                                confirm = ""
                                submitted = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.small,
                    ) { Text(if (busy) "Please wait…" else if (signup) "Create account" else "Log in") }
                    if (!signup && biometricAccount != null) {
                        OutlinedButton(
                            enabled = !busy && biometricAvailability == null,
                            onClick = {
                                vm.perform {
                                    val account = biometricAccount ?: error("Enter the account identifier first.")
                                    biometrics.unlock(
                                        account,
                                        { decrypted -> vm.perform { vm.accounts.biometricLogin(account, decrypted) } },
                                        { vm.notify(it) },
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Outlined.Fingerprint, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Log in with biometrics")
                        }
                        biometricAvailability?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            TextButton(
                onClick = {
                    signup = !signup
                    password = ""
                    confirm = ""
                    showPassword = false
                    showConfirm = false
                    submitted = false
                },
                enabled = !busy,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(if (signup) "Already have a local account? Log in" else "New here? Create local account")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Keep an encrypted backup. Uninstalling or clearing app data removes local records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
