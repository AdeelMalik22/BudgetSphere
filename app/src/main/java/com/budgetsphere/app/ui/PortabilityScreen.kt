package com.budgetsphere.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.budgetsphere.app.data.*
import com.budgetsphere.app.domain.*
import com.budgetsphere.app.domain.DocumentAuthorization

@Composable
fun PortabilityScreen(
    data: WorkspaceData,
    vm: AppViewModel,
    portability: Portability,
    hidden: Boolean,
) {
    var mode by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val busy by vm.busy.collectAsState()
    val scope = data.workspace.scope
    val authorization = remember(scope) { DocumentAuthorization() }
    val exportCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri
            ->
            val allowed = authorization.consume(vm.workspace.value?.scope, "CSV")
            if (uri != null && allowed)
                vm.perform("CSV exported") { portability.export(scope, uri, true) }
        }
    val exportJson =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            val allowed = authorization.consume(vm.workspace.value?.scope, "JSON")
            if (uri != null && allowed)
                vm.perform("JSON exported") { portability.export(scope, uri, false) }
        }
    val backup =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri ->
            val secret = password.toCharArray()
            password = ""
            confirm = ""
            val allowed = authorization.consume(vm.workspace.value?.scope, "Backup")
            if (uri != null && allowed)
                vm.perform("Encrypted backup saved") {
                    portability.backup(scope.account, uri, secret)
                }
            else secret.fill('\u0000')
        }
    val restore =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val secret = password.toCharArray()
            password = ""
            confirm = ""
            val allowed = authorization.consume(vm.workspace.value?.scope, "Restore")
            if (uri != null && allowed)
                vm.perform { vm.notify(portability.restore(scope.account, uri, secret)) }
            else secret.fill('\u0000')
        }
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(20.dp, 18.dp, 20.dp, 36.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ScreenHeader("Backup & export") }
        if (hidden) item { PrivacyNotice(true) }
        item {
            SectionCard("Export active profile") {
                Text(
                    "Export this workspace’s transactions and metadata in CSV or JSON. These files are unencrypted and exclude receipt images."
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !hidden && !busy, onClick = { mode = "CSV" }, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.TableChart, null); Spacer(Modifier.width(6.dp)); Text("CSV") }
                    OutlinedButton(enabled = !hidden && !busy, onClick = { mode = "JSON" }, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.DataObject, null); Spacer(Modifier.width(6.dp)); Text("JSON") }
                }
            }
        }
        item {
            SectionCard("Encrypted account backup") {
                Text(
                    "Back up every workspace, including receipts and preferences, with a separate passphrase of at least 12 characters."
                )
                Button(enabled = !hidden && !busy, onClick = { mode = "Backup" }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Lock, null); Spacer(Modifier.width(8.dp)); Text("Create encrypted backup") }
            }
        }
        item {
            SectionCard("Restore backup") {
                Text(
                    "Restore into new workspaces using your backup passphrase. This keeps your current workspaces."
                )
                OutlinedButton(enabled = !hidden && !busy, onClick = { mode = "Restore" }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("Restore encrypted backup") }
            }
        }
        item {
            Text(
                "Backups are limited to 80 MB before encryption. Keep the backup file and its passphrase somewhere you can access after reinstalling.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (mode.isNotEmpty() && !hidden)
        AlertDialog(
            onDismissRequest = {
                mode = ""
                password = ""
                confirm = ""
            },
            title = {
                Text(
                    when (mode) {
                        "CSV",
                        "JSON" -> "Export unencrypted data?"
                        "Backup" -> "Set backup passphrase"
                        else -> "Restore into new profiles?"
                    }
                )
            },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (mode in listOf("CSV", "JSON"))
                        Text(
                            "Anyone with this file can read its financial information. Choose a trusted destination."
                        )
                    else {
                        Text(
                            if (mode == "Backup")
                                "Keep this separate passphrase safe. It cannot be recovered."
                            else
                                "Existing records will be kept. Supported app appearance and privacy preferences will be restored from the backup. Enter its passphrase."
                        )
                        FormField("Backup passphrase", password, { password = it }, password = true)
                        if (mode == "Backup")
                            FormField(
                                "Confirm passphrase",
                                confirm,
                                { confirm = it },
                                password = true,
                            )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (mode) {
                            "CSV" -> {
                                authorization.authorize(scope, "CSV", !vm.hidden.value)
                                mode = ""
                                exportCsv.launch("BudgetSphere.csv")
                            }
                            "JSON" -> {
                                authorization.authorize(scope, "JSON", !vm.hidden.value)
                                mode = ""
                                exportJson.launch("BudgetSphere.json")
                            }
                            "Backup" -> {
                                if (password.length !in 12..256 || password != confirm)
                                    vm.notify("Use 12–256 characters and matching passphrases")
                                else {
                                    authorization.authorize(scope, "Backup", !vm.hidden.value)
                                    mode = ""
                                    backup.launch("BudgetSphere.bsp")
                                }
                            }
                            "Restore" -> {
                                if (password.length !in 12..256)
                                    vm.notify("Enter the backup passphrase (12–256 characters)")
                                else {
                                    authorization.authorize(scope, "Restore", !vm.hidden.value)
                                    mode = ""
                                    restore.launch(arrayOf("application/octet-stream", "*/*"))
                                }
                            }
                        }
                    }
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mode = ""
                        password = ""
                        confirm = ""
                    }
                ) {
                    Text("Cancel")
                }
            },
        )
}
