package com.budgetsphere.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budgetsphere.app.core.PrivacyPinState
import com.budgetsphere.app.core.RecoveryQuestions

@Composable
fun PrivacyPinSetupDialog(vm: AppViewModel, dismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var question by remember { mutableStateOf(RecoveryQuestions.first()) }
    var answer by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val pinError = if (submitted && pin.length != 4) "Use exactly 4 digits" else null
    val confirmError = if (submitted && pin != confirm) "PINs do not match" else null
    val answerError = if (submitted && answer.trim().isEmpty()) "Enter an answer" else null
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Protect financial details") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Choose a 4-digit PIN. You will only enter it once per app session.")
                Spacer(Modifier.height(12.dp))
                FormField("4-digit PIN", pin, { pin = it.filter(Char::isDigit).take(4) }, pin = true, error = pinError)
                FormField("Confirm PIN", confirm, { confirm = it.filter(Char::isDigit).take(4) }, pin = true, error = confirmError)
                Choice("Recovery question", question, RecoveryQuestions.map { it to it }) { question = it }
                FormField("Recovery answer", answer, { answer = it }, error = answerError)
                Spacer(Modifier.height(4.dp))
                Text("If you forget the PIN, this answer lets you reset it offline.", style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    submitted = true
                    if (pinError == null && confirmError == null && answerError == null)
                        vm.configurePrivacyPin(pin, question, answer) { dismiss() }
                },
            ) { Text("Enable protection") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

@Composable
fun PrivacyPinDisableDialog(vm: AppViewModel, dismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error = if (submitted && pin.length != 4) "Use your 4-digit PIN" else null
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Turn off privacy PIN?") },
        text = {
            Column {
                Text("Your financial details will be visible without a PIN.")
                Spacer(Modifier.height(12.dp))
                FormField("Privacy PIN", pin, { pin = it.filter(Char::isDigit).take(4) }, pin = true, error = error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                submitted = true
                if (error == null) vm.disablePrivacyPin(pin) { dismiss() }
            }) { Text("Turn off") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

@Composable
fun PrivacyPinGate(
    state: PrivacyPinState,
    vm: AppViewModel,
    dismiss: () -> Unit,
    onPin: (String) -> Unit,
    biometricAction: (() -> Unit)? = null,
) {
    var recovering by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val pinError = if (submitted && pin.length != 4) "Use exactly 4 digits" else null
    val answerError = if (submitted && answer.trim().isEmpty()) "Enter your recovery answer" else null
    val newPinError = if (submitted && newPin.length != 4) "Use exactly 4 digits" else null
    val confirmError = if (submitted && newPin != confirm) "PINs do not match" else null
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (recovering) "Reset privacy PIN" else "Unlock financial details") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (recovering) {
                    Text(state.question ?: "Answer your recovery question")
                    Spacer(Modifier.height(12.dp))
                    FormField("Recovery answer", answer, { answer = it }, error = answerError)
                    FormField("New 4-digit PIN", newPin, { newPin = it.filter(Char::isDigit).take(4) }, pin = true, error = newPinError)
                    FormField("Confirm new PIN", confirm, { confirm = it.filter(Char::isDigit).take(4) }, pin = true, error = confirmError)
                } else {
                    Text("Unlock once and keep using the app until you log out or close it.")
                    Spacer(Modifier.height(12.dp))
                    FormField("Privacy PIN", pin, { pin = it.filter(Char::isDigit).take(4) }, pin = true, error = pinError)
                    TextButton(onClick = { recovering = true; submitted = false }) { Text("Forgot PIN?") }
                    biometricAction?.let {
                        OutlinedButton(enabled = !busy, onClick = it, modifier = Modifier.fillMaxWidth()) { Text("Use biometrics") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                submitted = true
                if (!recovering) {
                    if (pinError == null) onPin(pin)
                } else if (answerError == null && newPinError == null && confirmError == null) {
                    vm.resetPrivacyPin(answer, newPin, dismiss)
                }
            }) { Text(if (recovering) "Reset PIN" else "Unlock") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}
