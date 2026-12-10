package com.budgetsphere.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.budgetsphere.app.core.Biometrics
import com.budgetsphere.app.core.cancelReminders
import com.budgetsphere.app.data.*
import com.budgetsphere.app.domain.*
import java.security.MessageDigest

@Composable
fun BudgetApp(
    vm: AppViewModel,
    biometrics: Biometrics,
    receipts: ReceiptStore,
    portability: Portability,
) {
    val account by vm.session.collectAsStateWithLifecycle()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            vm.message.value = null
            snackbar.showSnackbar(it)
        }
    }
    BudgetSphereTheme(prefs.theme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
                key(account?.id) {
                    if (account == null) AuthScreen(vm, biometrics)
                    else AccountWorkspace(vm, biometrics, receipts, portability)
                }
            }
        }
    }
}

@Composable
private fun AccountWorkspace(
    vm: AppViewModel,
    biometrics: Biometrics,
    receipts: ReceiptStore,
    portability: Portability,
) {
    val workspace by vm.workspace.collectAsStateWithLifecycle()
    val hidden by vm.hidden.collectAsStateWithLifecycle()
    var manage by remember { mutableStateOf(false) }
    if (workspace == null || manage) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (workspace != null) {
                    TextButton(onClick = { manage = false }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Back to workspace")
                    }
                } else BrandMark()
                Spacer(Modifier.weight(1f))
                TextButton(onClick = vm::logout) { Text("Log out") }
            }
            Box(Modifier.weight(1f)) { ProfilesScreen(vm, { manage = false }, hidden) }
        }
        return
    }
    val selected = workspace ?: return
    key(selected.scope, selected.profile) {
        var retry by remember { mutableIntStateOf(0) }
        val flow = remember(selected, retry) { vm.finance.observeWorkspace(selected).asLoadState() }
        val load by key(flow) { flow.collectAsStateWithLifecycle(initialValue = LoadState.Loading) }
        when (val state = load) {
            LoadState.Loading ->
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            is LoadState.Ready ->
                WorkspaceNavigation(
                    state.data,
                    vm,
                    biometrics,
                    receipts,
                    portability,
                    { manage = true },
                )
            LoadState.Failed ->
                Column(
                    Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EmptyState(
                        "Workspace unavailable",
                        "We couldn't read this workspace. Check available storage, then retry.",
                    )
                    Button(onClick = { retry++ }) { Text("Retry") }
                    TextButton(onClick = { manage = true }) { Text("Manage profiles") }
                    TextButton(onClick = vm::logout) { Text("Log out") }
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceNavigation(
    data: WorkspaceData,
    vm: AppViewModel,
    biometrics: Biometrics,
    receipts: ReceiptStore,
    portability: Portability,
    manageProfiles: () -> Unit,
) {
    val hidden by vm.hidden.collectAsStateWithLifecycle()
    val account by vm.session.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val privacyPin by vm.privacyPin.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var switcher by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    var challenge by remember { mutableLongStateOf(0) }
    var enrollment by remember { mutableStateOf(false) }
    var deletion by remember { mutableStateOf("") }
    val tabs =
        listOf(
            "Home" to Icons.Outlined.Home,
            "Transactions" to Icons.AutoMirrored.Outlined.ReceiptLong,
            "Analytics" to Icons.Outlined.BarChart,
            "Budgets" to Icons.Outlined.AccountBalanceWallet,
            "Settings" to Icons.Outlined.Settings,
        )
    fun navigate(destination: String) {
        nav.navigate(destination) {
            popUpTo("Home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    fun togglePrivacy() {
        if (!hidden) {
            vm.privacy.hide()
            return
        }
        challenge = vm.privacy.challenge()
        if (privacyPin.enabled) reveal = true
        else vm.revealWithoutPin(data.workspace.scope, challenge) {}
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Box {
                            Row(
                                Modifier.clip(MaterialTheme.shapes.small).clickable(
                                    onClick = { switcher = true },
                                    role = Role.Button,
                                ).heightIn(min = 48.dp).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                IconTile(
                                    if (hidden) Icons.Outlined.Lock else categoryIcon(data.workspace.profile.icon),
                                    if (hidden) MaterialTheme.colorScheme.surfaceVariant else Color(data.workspace.profile.color).copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.onSurface,
                                )
                                Column(Modifier.weight(1f, fill = false)) {
                                    Text("Workspace", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (hidden) "Private workspace" else data.workspace.profile.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                                }
                                Icon(Icons.Outlined.ExpandMore, "Switch profile", modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(switcher, { switcher = false }) {
                                profiles.forEachIndexed { index, profile ->
                                    DropdownMenuItem(
                                        text = { Text(if (hidden) "Private workspace ${index + 1}" else profile.name) },
                                        leadingIcon = { Icon(if (hidden) Icons.Outlined.Lock else categoryIcon(profile.icon), null) },
                                        onClick = {
                                            switcher = false
                                            vm.select(profile.id)
                                        },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Manage profiles") },
                                    leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                    onClick = {
                                        switcher = false
                                        manageProfiles()
                                    },
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        if (route != null && tabs.none { it.first == route }) {
                            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
                        }
                    },
                    actions = {
                        FilledTonalIconButton(
                            onClick = ::togglePrivacy,
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Icon(
                                if (hidden) Icons.Outlined.Lock else Icons.Outlined.Visibility,
                                if (hidden) "Show financial information" else "Hide all financial information",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = { WorkspaceTabs(tabs, route, ::navigate) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            NavHost(
                nav,
                startDestination = "Home",
                modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            ) {
                composable("Home") {
                    Dashboard(
                        data,
                        vm,
                        hidden,
                        { kind -> nav.navigate("add/$kind") },
                        { id -> nav.navigate("transaction/$id") },
                        ::navigate,
                        ::togglePrivacy,
                    )
                }
                composable("Transactions") {
                    TransactionsScreen(
                        data,
                        vm,
                        hidden,
                        { nav.navigate("transaction/$it") },
                        { nav.navigate("add/EXPENSE") },
                    )
                }
                composable("Analytics") { AnalyticsScreen(data, vm, hidden) }
                composable("Budgets") { BudgetsScreen(data, vm, hidden) }
                composable("Settings") {
                    SettingsScreen(
                        data,
                        vm,
                        biometrics,
                        hidden,
                        { if (it == "Profiles") manageProfiles() else nav.navigate(it) },
                        { enrollment = true },
                        { deletion = "account" },
                        { deletion = "profile" },
                    )
                }
                composable("Categories") { CategoriesScreen(data, vm, hidden) }
                composable("Portability") { PortabilityScreen(data, vm, portability, hidden) }
                composable("add/{kind}") { back ->
                    TransactionForm(data, vm, null, back.arguments?.getString("kind") ?: "EXPENSE") { id
                        ->
                        nav.popBackStack()
                        nav.navigate("transaction/$id")
                    }
                }
                composable("edit/{id}") { back ->
                    val tx = data.transactions.find { it.id == back.arguments?.getString("id") }
                    if (tx != null) TransactionForm(data, vm, tx, tx.kind) { nav.popBackStack() }
                    else EmptyState("Transaction unavailable", "It may have been deleted.")
                }
                composable("transaction/{id}") { back ->
                    val tx = data.transactions.find { it.id == back.arguments?.getString("id") }
                    if (tx != null)
                        TransactionDetails(
                            data,
                            tx,
                            vm,
                            hidden,
                            { nav.navigate("edit/${tx.id}") },
                            { nav.popBackStack() },
                        ) {
                            Receipts(data, tx, receipts, vm, hidden)
                        }
                    else EmptyState("Transaction unavailable", "It may have been deleted.")
                }
            }
        }
    }
    if (reveal)
        PrivacyPinGate(
            privacyPin,
            vm,
            { reveal = false },
            { pin -> vm.revealWithPin(pin, data.workspace.scope, challenge) { reveal = false } },
            biometricAction =
                if (account?.biometricCipher != null && biometrics.availability() == null) {
                    {
                        val captured = account!!
                        biometrics.unlock(
                            captured,
                            { plain ->
                                val valid =
                                    MessageDigest.isEqual(
                                        plain,
                                        captured.id.toByteArray(Charsets.UTF_8),
                                    )
                                plain.fill(0)
                                if (
                                    vm.privacy.revealAfterVerification(
                                        challenge,
                                        data.workspace.scope,
                                        valid,
                                    )
                                )
                                    reveal = false
                                else vm.notify("Verification expired. Values remain hidden.")
                            },
                            { vm.notify(it) },
                        )
                    }
                } else null,
        )
    if (enrollment)
        PasswordGate(
            "Confirm password to enable biometrics",
            vm,
            { enrollment = false },
            { password ->
                vm.perform {
                    require(vm.accounts.verify(password.toCharArray())) { "Incorrect password" }
                    val captured = vm.accounts.requireAccount()
                    biometrics.enroll(
                        captured,
                        { cipher, iv ->
                            vm.perform("Biometric unlock enabled") {
                                vm.accounts.enableBiometric(captured.id, cipher, iv)
                                enrollment = false
                            }
                        },
                        { vm.notify(it) },
                    )
                }
            },
        )
    if (deletion.isNotEmpty())
        PasswordGate(
            if (deletion == "account") "Permanently delete this account?"
            else "Permanently delete this profile?",
            vm,
            { deletion = "" },
            { password ->
                val target = deletion
                vm.perform("Data deleted") {
                    require(vm.accounts.verify(password.toCharArray())) { "Incorrect password" }
                    if (target == "profile") vm.finance.deleteProfile(data.workspace.scope.profile)
                    else {
                        vm.finance.deleteCurrentAccount()
                        cancelReminders(context)
                    }
                    deletion = ""
                }
            },
            warning =
                "This cannot be undone. All associated transactions, categories, budgets, and receipts will be deleted. Enter your account password to confirm.",
        )
}

@Composable
private fun WorkspaceTabs(
    tabs: List<Pair<String, ImageVector>>,
    route: String?,
    navigate: (String) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.widthIn(max = 620.dp).fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 5.dp).selectableGroup(),
            ) {
                for ((label, icon) in tabs) {
                    val selected = route == label
                    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        Modifier.weight(1f).heightIn(min = 56.dp).clip(MaterialTheme.shapes.small)
                            .selectable(selected = selected, onClick = { navigate(label) }, role = Role.Tab)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    ) {
                        Box(
                            Modifier.size(width = 44.dp, height = 28.dp).clip(MaterialTheme.shapes.small)
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
                        }
                        Text(label, maxLines = 2, color = color, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordGate(
    title: String,
    vm: AppViewModel,
    dismiss: () -> Unit,
    submit: (String) -> Unit,
    biometricAction: (() -> Unit)? = null,
    warning: String? = null,
) {
    var password by remember { mutableStateOf("") }
    val busy by vm.busy.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                warning?.let { Text(it) }
                FormField("Account password", password, { password = it }, password = true)
                if (biometricAction != null)
                    OutlinedButton(enabled = !busy, onClick = biometricAction) {
                        Text("Use biometrics")
                    }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    val value = password
                    password = ""
                    submit(value)
                },
            ) {
                Text("Verify password")
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}
