package dev.personal.glyphlab

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.phoenix.nothingwidget.ui.components.BackButton
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppTheme
import io.github.muntashirakon.adb.android.AdbMdns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

/**
 * Settings page for the Essential Key: turn on the accessibility service,
 * make sure Nothing OS no longer handles the key, and choose the three press actions.
 */
@Composable
internal fun EssentialKeySettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val store = remember { EssentialKeyStore(context) }
    val packageManager = context.packageManager

    var accessOn by remember { mutableStateOf(isEssentialKeyServiceEnabled(context)) }
    var stockStates by remember { mutableStateOf(defaultKeyAppStates(context)) }
    var stockBusy by remember { mutableStateOf(false) }
    var stockOpToRun by remember { mutableStateOf<StockKeyAppOperation?>(null) }
    var pendingStockOp by remember { mutableStateOf<StockKeyAppOperation?>(null) }
    var stockPermissionResult by remember { mutableStateOf<Int?>(null) }
    var setupForOp by remember { mutableStateOf<StockKeyAppOperation?>(null) }
    var wirelessForOp by remember { mutableStateOf<StockKeyAppOperation?>(null) }
    var manualForOp by remember { mutableStateOf<StockKeyAppOperation?>(null) }
    var actions by remember {
        mutableStateOf(EssentialGesture.entries.associateWith { store.action(it) })
    }
    var appPackages by remember {
        mutableStateOf(EssentialGesture.entries.associateWith { store.appPackage(it) })
    }
    val appLabels = remember(appPackages) {
        appPackages.values.filterNotNull().distinct().associateWith { packageName ->
            appLabel(packageManager, packageName)
        }
    }
    var actionPickerFor by remember { mutableStateOf<EssentialGesture?>(null) }
    var appPickerFor by remember { mutableStateOf<EssentialGesture?>(null) }

    val stockInstalled = stockStates.values.any { it != DefaultKeyAppState.MISSING }
    val stockActive = stockStates.values.any { it == DefaultKeyAppState.ENABLED }
    val stockAction = if (stockActive) StockKeyAppOperation.DISABLE else StockKeyAppOperation.RESTORE

    fun openAccessibilitySettings() {
        if (!launchActivity(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))) {
            Toast.makeText(context, "Open Settings, then Accessibility.", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestStockOp(operation: StockKeyAppOperation) {
        if (stockBusy) return
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) {
            setupForOp = operation
            return
        }
        val granted = runCatching { Shizuku.checkSelfPermission() }
            .getOrDefault(PackageManager.PERMISSION_DENIED) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            stockOpToRun = operation
            return
        }
        pendingStockOp = operation
        runCatching { Shizuku.requestPermission(SHIZUKU_REQUEST_CODE) }
            .onFailure {
                pendingStockOp = null
                setupForOp = operation
            }
    }

    LifecycleResumeEffect(Unit) {
        accessOn = isEssentialKeyServiceEnabled(context)
        stockStates = defaultKeyAppStates(context)
        onPauseOrDispose { }
    }

    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_REQUEST_CODE) stockPermissionResult = grantResult
        }
        Shizuku.addRequestPermissionResultListener(listener)
        onDispose { Shizuku.removeRequestPermissionResultListener(listener) }
    }

    LaunchedEffect(stockPermissionResult) {
        val result = stockPermissionResult ?: return@LaunchedEffect
        stockPermissionResult = null
        val operation = pendingStockOp
        pendingStockOp = null
        if (result == PackageManager.PERMISSION_GRANTED && operation != null) {
            stockOpToRun = operation
        } else if (operation != null) {
            Toast.makeText(
                context,
                "Allow Nothing Lab inside Shizuku, then tap again.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    LaunchedEffect(stockOpToRun) {
        val operation = stockOpToRun ?: return@LaunchedEffect
        stockBusy = true
        val error = withContext(Dispatchers.IO) { applyStockKeyAppOperation(context, operation) }
        stockBusy = false
        stockOpToRun = null
        stockStates = defaultKeyAppStates(context)
        val message = when {
            error != null -> "Could not update Nothing OS key apps: $error"
            else -> stockKeyAppsResultMessage(operation)
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.background, colors.backgroundMuted)))
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BackButton(onClick = onDismiss)
                Text("Essential Key", style = AppTheme.typography.title, color = colors.textPrimary)

                SettingsGroup("Setup") {
                    SettingsRow(
                        title = "Accessibility access",
                        subtitle = "Essential Key access",
                        status = (if (accessOn) "On" else "Off") to accessOn,
                        onClick = { openAccessibilitySettings() },
                    )
                    if (stockInstalled) {
                        SettingsRow(
                            title = "Nothing OS Essential Key",
                            subtitle = when {
                                stockBusy -> "Updating Nothing OS key apps…"
                                stockActive -> "Nothing OS still opens its own screens first. Turn off its key apps to use your press actions."
                                else -> "Nothing OS key apps are off. Your press actions now handle the key."
                            },
                            status = when {
                                stockBusy -> "Working" to true
                                stockActive -> "Active" to false
                                else -> "Inactive" to true
                            },
                            onClick = if (stockBusy) null else {
                                { requestStockOp(stockAction) }
                            },
                        )
                    }
                }

                if (!accessOn) {
                    Text(
                        "If Android greys out the switch, open App info, tap the menu and choose Allow restricted settings.",
                        style = AppTheme.typography.category,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                SettingsGroup("Press actions") {
                    EssentialGesture.entries.forEach { gesture ->
                        SettingsRow(
                            title = gesture.label,
                            subtitle = actionSummary(
                                action = actions[gesture] ?: EssentialAction.DO_NOTHING,
                                packageName = appPackages[gesture],
                                appLabels = appLabels,
                            ),
                            onClick = { actionPickerFor = gesture },
                            trailing = { SettingsAction("Change") },
                        )
                    }
                }
            }
        }
    }

    actionPickerFor?.let { gesture ->
        ChoiceDialog(
            title = "${gesture.label} action",
            options = EssentialAction.entries,
            selected = actions[gesture] ?: EssentialAction.DO_NOTHING,
            label = { it.label },
            onDismiss = { actionPickerFor = null },
            onPick = { action ->
                if (action == EssentialAction.LAUNCH_APP) {
                    actionPickerFor = null
                    appPickerFor = gesture
                } else {
                    store.setAction(gesture, action)
                    actions = actions + (gesture to action)
                    actionPickerFor = null
                }
            },
        )
    }

    appPickerFor?.let { gesture ->
        AppPickerDialog(
            selectedPackage = appPackages[gesture],
            onDismiss = { appPickerFor = null },
            onPick = { packageName ->
                store.setAction(gesture, EssentialAction.LAUNCH_APP)
                store.setAppPackage(gesture, packageName)
                actions = actions + (gesture to EssentialAction.LAUNCH_APP)
                appPackages = appPackages + (gesture to packageName)
                appPickerFor = null
            },
        )
    }

    setupForOp?.let { operation ->
        StockKeySetupDialog(
            operation = operation,
            states = stockStates,
            onDismiss = { setupForOp = null },
            onTryAgain = {
                setupForOp = null
                requestStockOp(operation)
            },
            onUseWireless = {
                setupForOp = null
                OnDevicePairingSession.reset(
                    requiresCode = !OnDeviceAdbPrefs(context).paired,
                )
                wirelessForOp = operation
            },
        )
    }

    wirelessForOp?.let { operation ->
        OnDeviceKeySetupDialog(
            operation = operation,
            onDismiss = { wirelessForOp = null },
            onApplied = {
                wirelessForOp = null
                stockStates = defaultKeyAppStates(context)
                Toast.makeText(
                    context,
                    stockKeyAppsResultMessage(operation),
                    Toast.LENGTH_LONG,
                ).show()
            },
            onUseManual = {
                OnDevicePairingService.stop(context)
                wirelessForOp = null
                manualForOp = operation
            },
        )
    }

    manualForOp?.let { operation ->
        OnDeviceManualSetupDialog(
            operation = operation,
            onDismiss = { manualForOp = null },
            onApplied = {
                manualForOp = null
                stockStates = defaultKeyAppStates(context)
                Toast.makeText(
                    context,
                    stockKeyAppsResultMessage(operation),
                    Toast.LENGTH_LONG,
                ).show()
            },
        )
    }
}

@Composable
private fun StockKeySetupDialog(
    operation: StockKeyAppOperation,
    states: Map<String, DefaultKeyAppState>,
    onDismiss: () -> Unit,
    onTryAgain: () -> Unit,
    onUseWireless: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val canOpenShizuku = remember {
        runCatching { context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE) != null }
            .getOrDefault(false)
    }
    var showOtherWays by remember { mutableStateOf(false) }
    val appsToChange = remember(states, operation) {
        stockKeyAppsFor(operation, states)
    }
    val commands = remember(appsToChange) {
        appsToChange.map { app ->
            when (operation) {
                StockKeyAppOperation.DISABLE ->
                    "adb shell pm disable-user --user 0 ${app.packageName}"
                StockKeyAppOperation.RESTORE ->
                    "adb shell pm enable --user 0 ${app.packageName}"
            }
        }
    }
    val title = when (operation) {
        StockKeyAppOperation.DISABLE -> "Turn off Nothing OS key apps"
        StockKeyAppOperation.RESTORE -> "Turn Nothing OS key apps back on"
    }
    val body = when (operation) {
        StockKeyAppOperation.DISABLE ->
            "Nothing Lab's press actions work on their own only after Nothing OS's key apps stop opening their own screens. The apps below are only disabled, not uninstalled."
        StockKeyAppOperation.RESTORE ->
            "Turn Nothing OS's key apps back on so Nothing OS opens its own screens again. Nothing Lab's accessibility access stays on."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.divider, shape)
                .padding(vertical = 10.dp),
        ) {
            Text(
                text = title,
                style = AppTheme.typography.section,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp).padding(top = 6.dp, bottom = 8.dp),
            )
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(body, style = AppTheme.typography.category, color = colors.textSecondary)
                Text(
                    "Nothing OS key apps",
                    style = AppTheme.typography.cardTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    defaultKeyApps.forEach { app ->
                        val state = states[app.packageName] ?: DefaultKeyAppState.MISSING
                        val status = when (state) {
                            DefaultKeyAppState.ENABLED -> if (operation == StockKeyAppOperation.DISABLE) {
                                "Will be disabled"
                            } else {
                                "Already enabled"
                            }
                            DefaultKeyAppState.DISABLED -> if (operation == StockKeyAppOperation.RESTORE) {
                                "Will be enabled"
                            } else {
                                "Already disabled"
                            }
                            DefaultKeyAppState.MISSING -> "Not installed"
                        }
                        val changes = (operation == StockKeyAppOperation.DISABLE &&
                            state == DefaultKeyAppState.ENABLED) ||
                            (operation == StockKeyAppOperation.RESTORE &&
                                state == DefaultKeyAppState.DISABLED)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                app.label,
                                style = AppTheme.typography.subtitle,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                status,
                                style = AppTheme.typography.category,
                                color = if (changes) colors.primary else colors.textMuted,
                            )
                        }
                    }
                }
                if (appsToChange.isEmpty()) {
                    Text(
                        if (operation == StockKeyAppOperation.DISABLE) {
                            "All Nothing OS key apps are already disabled. Close this screen."
                        } else {
                            "All Nothing OS key apps are already enabled. Close this screen."
                        },
                        style = AppTheme.typography.category,
                        color = colors.textSecondary,
                    )
                } else {
                    Text(
                        if (operation == StockKeyAppOperation.DISABLE) {
                            "Continue on this phone to turn these apps off. Keep Wi-Fi on during setup."
                        } else {
                            "Continue on this phone to turn these apps back on. Keep Wi-Fi on during setup."
                        },
                        style = AppTheme.typography.category,
                        color = colors.textSecondary,
                    )
                    PrimaryActionButton(
                        text = "Continue on this phone",
                        onClick = onUseWireless,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = { showOtherWays = !showOtherWays },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(
                            if (showOtherWays) "Hide other options" else "Other setup options",
                            style = AppTheme.typography.button,
                            color = colors.primary,
                        )
                    }
                    if (showOtherWays) {
                        if (canOpenShizuku) {
                            Text(
                                "Using Shizuku? Open it, allow Nothing Lab, then tap Check again.",
                                style = AppTheme.typography.category,
                                color = colors.textSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = {
                                        if (!openShizuku(context)) {
                                            Toast.makeText(
                                                context,
                                                "Open Shizuku from your app drawer.",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                ) {
                                    Text("Open Shizuku", style = AppTheme.typography.button, color = colors.primary)
                                }
                                TextButton(onClick = onTryAgain) {
                                    Text("Check again", style = AppTheme.typography.button, color = colors.primary)
                                }
                            }
                        }
                        if (commands.isNotEmpty()) {
                            AdbCommands("From a computer with ADB", commands)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Close", style = AppTheme.typography.button, color = colors.primary)
                }
            }
        }
    }
}

@Composable
private fun OnDeviceKeySetupDialog(
    operation: StockKeyAppOperation,
    onDismiss: () -> Unit,
    onApplied: () -> Unit,
    onUseManual: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val stage by OnDevicePairingSession.stage.collectAsState()
    val message by OnDevicePairingSession.message.collectAsState()
    val requiresCode by OnDevicePairingSession.requiresCode.collectAsState()

    var localNetworkGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 37 ||
                context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var notificationsGranted by remember {
        mutableStateOf(
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var developerOptionsOn by remember { mutableStateOf(areDeveloperOptionsEnabled(context)) }
    fun refreshPermissions() {
        localNetworkGranted = Build.VERSION.SDK_INT < 37 ||
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) ==
            PackageManager.PERMISSION_GRANTED
        notificationsGranted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        developerOptionsOn = areDeveloperOptionsEnabled(context)
    }
    fun missingPermissions(): Array<String> {
        val missing = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 37 &&
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            missing += Manifest.permission.ACCESS_LOCAL_NETWORK
        }
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            missing += Manifest.permission.POST_NOTIFICATIONS
        }
        return missing.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { refreshPermissions() }

    LaunchedEffect(Unit) {
        refreshPermissions()
        val missing = missingPermissions()
        if (missing.isNotEmpty()) permissionLauncher.launch(missing)
    }
    LifecycleResumeEffect(Unit) {
        refreshPermissions()
        onPauseOrDispose { }
    }
    LaunchedEffect(stage) {
        if (stage == OnDevicePairingStage.SUCCESS) onApplied()
    }

    val permissionsReady = localNetworkGranted && notificationsGranted
    val inProgress = stage == OnDevicePairingStage.PAIRING ||
        stage == OnDevicePairingStage.CONNECTING ||
        stage == OnDevicePairingStage.APPLYING
    val title = when (operation) {
        StockKeyAppOperation.DISABLE -> "Turn off Nothing OS key apps"
        StockKeyAppOperation.RESTORE -> "Turn Nothing OS key apps back on"
    }
    val body = when (operation) {
        StockKeyAppOperation.DISABLE ->
            "Nothing Lab's press actions can work on their own only after Nothing OS's key apps stop opening their own screens. The apps are only disabled, not uninstalled."
        StockKeyAppOperation.RESTORE ->
            "Turn Nothing OS's key apps back on so Nothing OS opens its own screens again. Nothing Lab's accessibility access stays on."
    }
    val dismiss = {
        OnDevicePairingService.stop(context)
        onDismiss()
    }

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.background, colors.backgroundMuted)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BackButton(onClick = dismiss)
                Text(title, style = AppTheme.typography.title, color = colors.textPrimary)
                Text(body, style = AppTheme.typography.category, color = colors.textSecondary)

                if (!permissionsReady) {
                    SettingsGroup("Allow access") {
                        Text(
                            "Allow Nearby devices and Notifications for Nothing Lab so it can find Wireless debugging and show the code prompt.",
                            style = AppTheme.typography.category,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                    PrimaryActionButton(
                        text = "Allow access",
                        enabled = missingPermissions().isNotEmpty(),
                        onClick = {
                            val missing = missingPermissions()
                            if (missing.isNotEmpty()) permissionLauncher.launch(missing)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = { openAppSettings(context) },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Open app settings", style = AppTheme.typography.button, color = colors.primary)
                    }
                    Text(
                        "If the allow prompt does not appear, allow both permissions in app settings.",
                        style = AppTheme.typography.category,
                        color = colors.textMuted,
                    )
                } else if (!developerOptionsOn) {
                    SettingsGroup("Developer options is off") {
                        SetupStep(
                            number = 1,
                            title = "Open About phone",
                            text = "Tap the button below, then find About phone.",
                        )
                        SetupStep(
                            number = 2,
                            title = "Tap Build number 7 times",
                            text = "Developer options will unlock. Enter your screen lock if asked.",
                        )
                        SetupStep(
                            number = 3,
                            title = "Come back to Nothing Lab",
                            text = "Then tap Open settings again to continue.",
                        )
                    }
                    PrimaryActionButton(
                        text = "Open About phone",
                        onClick = {
                            if (openAboutPhone(context)) {
                                Toast.makeText(
                                    context,
                                    "Find About phone and tap Build number 7 times.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Open Settings > About phone, then tap Build number 7 times.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    SettingsGroup(if (requiresCode) "Three quick steps" else "Two quick steps") {
                        SetupStep(
                            number = 1,
                            title = "Open Wireless debugging",
                            text = "Tap Open settings below, then go to System > Developer options > Wireless debugging.",
                        )
                        if (requiresCode) {
                            SetupStep(
                                number = 2,
                                title = "Start pairing",
                                text = "Turn on Wireless debugging, then tap Pair device with pairing code.",
                            )
                            SetupStep(
                                number = 3,
                                title = "Enter the code",
                                text = "Pull down notifications and tap Reply on the Nothing Lab notification. Enter the 6-digit code shown in Settings.",
                            )
                        } else {
                            SetupStep(
                                number = 2,
                                title = "Turn on Wireless debugging",
                                text = "Nothing Lab finishes the rest automatically. No pairing code is needed.",
                            )
                        }
                    }

                    when (stage) {
                        OnDevicePairingStage.READY -> Text(
                            "Pairing code requested. Pull down notifications and reply with the code shown in Settings.",
                            style = AppTheme.typography.category,
                            color = colors.textSecondary,
                        )
                        OnDevicePairingStage.WAITING -> Text(
                            message ?: if (requiresCode) {
                                "Waiting for Wireless debugging..."
                            } else {
                                "Waiting for Wireless debugging. Nothing Lab finishes automatically once it is on."
                            },
                            style = AppTheme.typography.category,
                            color = if (message != null) colors.alert else colors.textSecondary,
                        )
                        OnDevicePairingStage.PAIRING,
                        OnDevicePairingStage.CONNECTING,
                        OnDevicePairingStage.APPLYING -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.primary,
                                strokeWidth = 2.dp,
                            )
                            Text(
                                when (stage) {
                                    OnDevicePairingStage.PAIRING -> "Pairing with this phone..."
                                    OnDevicePairingStage.CONNECTING -> "Finishing up on this phone..."
                                    else -> if (operation == StockKeyAppOperation.DISABLE) {
                                        "Turning off Nothing OS key apps..."
                                    } else {
                                        "Turning Nothing OS key apps back on..."
                                    }
                                },
                                style = AppTheme.typography.category,
                                color = colors.textSecondary,
                            )
                        }
                        OnDevicePairingStage.FAILED -> Text(
                            message ?: "Couldn't finish setup.",
                            style = AppTheme.typography.category,
                            color = colors.alert,
                        )
                        OnDevicePairingStage.CANCELLED -> Text(
                            "Pairing stopped.",
                            style = AppTheme.typography.category,
                            color = colors.textSecondary,
                        )
                        OnDevicePairingStage.SUCCESS,
                        OnDevicePairingStage.IDLE -> Unit
                    }

                    PrimaryActionButton(
                        text = when (stage) {
                            OnDevicePairingStage.FAILED,
                            OnDevicePairingStage.CANCELLED -> "Try again"
                            else -> "Open settings"
                        },
                        enabled = !inProgress,
                        onClick = {
                            OnDevicePairingService.start(context, operation)
                            val hint = if (requiresCode) {
                                "In Settings, open Developer options > Wireless debugging."
                            } else {
                                "In Settings, turn on Wireless debugging."
                            }
                            if (openDeveloperOptions(context)) {
                                Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Open Settings > Developer options > Wireless debugging.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                TextButton(
                    onClick = {
                        OnDevicePairingService.stop(context)
                        onUseManual()
                    },
                    enabled = !inProgress,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Use split-screen setup instead", style = AppTheme.typography.button, color = colors.primary)
                }

                Text(
                    "When setup finishes, you can turn Wireless debugging off.",
                    style = AppTheme.typography.category,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun SetupStep(number: Int, title: String, text: String) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = AppTheme.typography.button, color = colors.primary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = AppTheme.typography.cardTitle, color = colors.primary)
            Text(text, style = AppTheme.typography.category, color = colors.textSecondary)
        }
    }
}

@Composable
private fun OnDeviceManualSetupDialog(
    operation: StockKeyAppOperation,
    onDismiss: () -> Unit,
    onApplied: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    val prefs = remember { OnDeviceAdbPrefs(context) }
    var localNetworkGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 37 ||
                context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val localNetworkPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> localNetworkGranted = granted }
    var code by remember { mutableStateOf("") }
    var pairingPort by remember { mutableStateOf("") }
    var connectPort by remember {
        mutableStateOf(
            if (prefs.paired) {
                prefs.lastPort.takeIf { it > 0 }?.toString().orEmpty()
            } else {
                ""
            },
        )
    }
    var paired by remember { mutableStateOf(prefs.paired) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lastDetectedConnectPort by remember { mutableStateOf("") }
    var connectPortDetected by remember { mutableStateOf(false) }
    var autoRunDone by remember { mutableStateOf(false) }

    val pairingPortValue = pairingPort.toIntOrNull()?.takeIf { it in 1..65535 }
    val connectPortValue = connectPort.toIntOrNull()?.takeIf { it in 1..65535 }
    val pairingValid = code.length == 6 && pairingPortValue != null
    val connectValid = connectPortValue != null
    val title = when (operation) {
        StockKeyAppOperation.DISABLE -> "Turn off Nothing OS key apps"
        StockKeyAppOperation.RESTORE -> "Turn Nothing OS key apps back on"
    }
    val body = when (operation) {
        StockKeyAppOperation.DISABLE ->
            "Nothing Lab will disable Nothing OS's key apps from this phone using Wireless debugging. Keep Wi-Fi connected. Nothing is uninstalled."
        StockKeyAppOperation.RESTORE ->
            "Nothing Lab will turn Nothing OS's key apps back on from this phone using Wireless debugging. Keep Wi-Fi connected."
    }

    fun pair() {
        val port = pairingPortValue ?: return
        scope.launch {
            busy = true
            error = null
            val failure = pairOnDevice(context, port, code)
            busy = false
            if (failure != null) {
                error = failure.message
            } else {
                paired = true
                prefs.paired = true
                code = ""
                pairingPort = ""
                connectPort = ""
                connectPortDetected = false
                autoRunDone = false
                error = null
            }
        }
    }

    fun runOperation(port: Int) {
        scope.launch {
            busy = true
            error = null
            val failure = runOnDeviceKeyOperation(context, operation, port)
            busy = false
            if (failure == null) {
                prefs.lastPort = port
                onApplied()
            } else {
                if (failure.needsPairing) {
                    paired = false
                    prefs.paired = false
                    code = ""
                    pairingPort = ""
                    connectPort = ""
                    connectPortDetected = false
                    autoRunDone = false
                }
                error = failure.message
            }
        }
    }

    DisposableEffect(paired, localNetworkGranted) {
        if (!localNetworkGranted) {
            onDispose { }
        } else if (paired) {
            val discovery = AdbMdns(
                context.applicationContext,
                AdbMdns.SERVICE_TYPE_TLS_CONNECT,
            ) { _, port ->
                if (port > 0) {
                    scope.launch {
                        val value = port.toString()
                        connectPort = value
                        lastDetectedConnectPort = value
                        connectPortDetected = true
                    }
                }
            }
            discovery.start()
            onDispose { discovery.stop() }
        } else {
            val discovery = AdbMdns(
                context.applicationContext,
                AdbMdns.SERVICE_TYPE_TLS_PAIRING,
            ) { _, port ->
                if (port > 0) {
                    scope.launch {
                        pairingPort = port.toString()
                    }
                }
            }
            discovery.start()
            onDispose { discovery.stop() }
        }
    }

    LaunchedEffect(paired, connectPortDetected, lastDetectedConnectPort, busy, autoRunDone) {
        if (paired && connectPortDetected && !busy && !autoRunDone) {
            val port = lastDetectedConnectPort.toIntOrNull()?.takeIf { it in 1..65535 }
                ?: return@LaunchedEffect
            autoRunDone = true
            runOperation(port)
        }
    }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.background, colors.backgroundMuted)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BackButton(onClick = { if (!busy) onDismiss() })
                Text(title, style = AppTheme.typography.title, color = colors.textPrimary)
                Text(body, style = AppTheme.typography.category, color = colors.textSecondary)

                if (!paired) {
                    Text(
                        "Use split screen so Settings and Nothing Lab stay open together. Android closes the pairing popup when you switch apps.",
                        style = AppTheme.typography.category,
                        color = colors.textPrimary,
                    )
                    Text(
                        "1. In Settings, open System > Developer options > Wireless debugging.",
                        style = AppTheme.typography.category,
                        color = colors.textSecondary,
                    )
                    Text(
                        "2. Turn on Wireless debugging and tap Pair device with pairing code. Keep that popup open.",
                        style = AppTheme.typography.category,
                        color = colors.textSecondary,
                    )
                    Text(
                        "3. Type the 6-digit code from the popup. The pairing port is detected automatically, or type it if needed.",
                        style = AppTheme.typography.category,
                        color = colors.textSecondary,
                    )
                    AdbNumberField(
                        value = code,
                        onValueChange = { input ->
                            code = input.filter { it.isDigit() }.take(6)
                            error = null
                        },
                        label = "Pairing code",
                        placeholder = "6 digits",
                        enabled = !busy,
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    )
                    AdbNumberField(
                        value = pairingPort,
                        onValueChange = { input ->
                            pairingPort = portInput(input)
                            error = null
                        },
                        label = "Pairing port",
                        placeholder = "From the pairing popup",
                        enabled = !busy,
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                        errorText = if (pairingPort.isNotEmpty() && pairingPortValue == null) {
                            "Enter a port from 1 to 65535"
                        } else {
                            null
                        },
                    )
                    PrimaryActionButton(
                        text = if (busy) "Pairing…" else "Pair and continue",
                        enabled = pairingValid && !busy,
                        onClick = { pair() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let {
                        Text(it, style = AppTheme.typography.category, color = colors.alert)
                    }
                    TextButton(
                        onClick = {
                            paired = true
                            connectPort = ""
                            connectPortDetected = false
                            autoRunDone = false
                            error = null
                        },
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Already paired? Continue", style = AppTheme.typography.button, color = colors.primary)
                    }
                } else {
                    Text(
                        "Keep Wireless debugging on. The port is detected automatically, or enter it from the main Wireless debugging screen (for example 38143).",
                        style = AppTheme.typography.category,
                        color = colors.textSecondary,
                    )
                    AdbNumberField(
                        value = connectPort,
                        onValueChange = { input ->
                            connectPort = portInput(input)
                            error = null
                        },
                        label = "Wireless debugging port",
                        placeholder = "Example: 38143",
                        enabled = !busy,
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                        errorText = if (connectPort.isNotEmpty() && connectPortValue == null) {
                            "Enter a port from 1 to 65535"
                        } else {
                            null
                        },
                    )
                    PrimaryActionButton(
                        text = when {
                            busy -> "Connecting…"
                            operation == StockKeyAppOperation.DISABLE -> "Connect and turn off"
                            else -> "Connect and restore"
                        },
                        enabled = connectValid && !busy,
                        onClick = { connectPortValue?.let { runOperation(it) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let {
                        Text(it, style = AppTheme.typography.category, color = colors.alert)
                    }
                    TextButton(
                        onClick = {
                            paired = false
                            code = ""
                            pairingPort = ""
                            connectPort = ""
                            connectPortDetected = false
                            autoRunDone = false
                            error = null
                        },
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Pair again", style = AppTheme.typography.button, color = colors.primary)
                    }
                }

                if (Build.VERSION.SDK_INT >= 37 && !localNetworkGranted) {
                    Text(
                        "Allow local network access to detect the ports automatically, or type them below.",
                        style = AppTheme.typography.category,
                        color = colors.textSecondary,
                    )
                    TextButton(
                        onClick = {
                            localNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Allow port detection", style = AppTheme.typography.button, color = colors.primary)
                    }
                }

                Text(
                    "After this finishes, you can turn Wireless debugging off.",
                    style = AppTheme.typography.category,
                    color = colors.textMuted,
                )
            }
        }
    }
}

private fun portInput(raw: String): String =
    raw.substringAfterLast(':').filter { it.isDigit() }.take(5)

@Composable
private fun AdbNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    enabled: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    errorText: String? = null,
) {
    val colors = AppTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(label, style = AppTheme.typography.category, color = colors.textSecondary) },
        placeholder = { Text(placeholder, style = AppTheme.typography.category, color = colors.textMuted) },
        textStyle = AppTheme.typography.subtitle.copy(color = colors.textPrimary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        isError = errorText != null,
        supportingText = errorText?.let { text ->
            {
                Text(
                    text,
                    style = AppTheme.typography.category,
                    color = colors.alert,
                )
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            disabledTextColor = colors.textMuted,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.divider,
            disabledBorderColor = colors.divider,
            errorBorderColor = colors.alert,
            cursorColor = colors.primary,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            disabledContainerColor = colors.surface,
        ),
    )
}

private suspend fun pairOnDevice(context: Context, port: Int, code: String): OnDeviceAdbException? =
    withContext(Dispatchers.IO) {
        try {
            OnDeviceAdb.pair(context.applicationContext, port, code)
            null
        } catch (error: OnDeviceAdbException) {
            error
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Throwable) {
            OnDeviceAdbException("Pairing failed. Open Pair device with pairing code again and try again.")
        }
    }

private suspend fun runOnDeviceKeyOperation(
    context: Context,
    operation: StockKeyAppOperation,
    connectPort: Int,
): OnDeviceAdbException? = withContext(Dispatchers.IO) {
    try {
        OnDeviceAdb.applyStockKeyAppOperation(
            context.applicationContext,
            operation,
            connectPort,
        )
        null
    } catch (error: OnDeviceAdbException) {
        error
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (_: Throwable) {
        OnDeviceAdbException("Could not update Nothing OS key apps.")
    }
}

private fun launchActivity(context: Context, intent: Intent): Boolean =
    runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

private fun openShizuku(context: Context): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        ?: return false
    return launchActivity(context, intent)
}

private fun openDeveloperOptions(context: Context): Boolean =
    launchActivity(context, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))

private fun openAboutPhone(context: Context): Boolean =
    launchActivity(context, Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))

private fun areDeveloperOptionsEnabled(context: Context): Boolean =
    Settings.Global.getInt(
        context.contentResolver,
        Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
        0,
    ) != 0

private fun openAppSettings(context: Context): Boolean =
    launchActivity(
        context,
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ),
    )

private fun stockKeyAppsResultMessage(operation: StockKeyAppOperation): String = when (operation) {
    StockKeyAppOperation.DISABLE -> "Nothing OS key apps are off. Your press actions now work."
    StockKeyAppOperation.RESTORE -> "Nothing OS key apps are back on."
}

private fun actionSummary(
    action: EssentialAction,
    packageName: String?,
    appLabels: Map<String, String>,
): String = when {
    action != EssentialAction.LAUNCH_APP -> action.label
    packageName == null -> "${action.label} · No app chosen"
    else -> "${action.label} · ${appLabels[packageName] ?: packageName}"
}

private fun appLabel(packageManager: PackageManager, packageName: String): String = runCatching {
    val info = packageManager.getApplicationInfo(
        packageName,
        PackageManager.ApplicationInfoFlags.of(0),
    )
    packageManager.getApplicationLabel(info).toString()
}.getOrNull()?.takeIf { it.isNotBlank() } ?: packageName

@Composable
private fun AdbCommands(title: String, commands: List<String>) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val text = commands.joinToString("\n")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = AppTheme.typography.category,
            color = colors.textSecondary,
        )
        val shape = RoundedCornerShape(10.dp)
        Text(
            text,
            style = AppTheme.typography.category.copy(fontFamily = FontFamily.Monospace),
            color = colors.textPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.backgroundMuted)
                .border(1.dp, colors.divider, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        TextButton(
            onClick = {
                val copied = runCatching {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("ADB commands", text)) != null
                }.getOrDefault(false)
                Toast.makeText(
                    context,
                    if (copied) "ADB commands copied" else "Could not copy commands",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            modifier = Modifier.align(Alignment.End),
        ) {
            Text("Copy commands", style = AppTheme.typography.button, color = colors.primary)
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PickerCard(title = title, onDismiss = onDismiss) {
            LazyColumn(modifier = Modifier.heightIn(max = 430.dp)) {
                items(options) { option ->
                    PickerRow(
                        text = label(option),
                        selected = option == selected,
                        onClick = { onPick(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppPickerDialog(
    selectedPackage: String?,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val apps by produceState<List<AppEntry>?>(initialValue = null, key1 = context) {
        value = withContext(Dispatchers.IO) { loadLaunchableApps(context) }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PickerCard(title = "Choose app", onDismiss = onDismiss) {
            val loaded = apps
            if (loaded == null) {
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = colors.primary,
                        strokeWidth = 2.dp,
                    )
                }
            } else if (loaded.isEmpty()) {
                Text(
                    "No apps can be opened on this phone.",
                    style = AppTheme.typography.category,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 430.dp)) {
                    items(loaded, key = { it.packageName }) { app ->
                        PickerRow(
                            text = app.label,
                            selected = app.packageName == selectedPackage,
                            onClick = { onPick(app.packageName) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerCard(
    title: String,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    content: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider, shape)
            .padding(vertical = 10.dp),
    ) {
        Text(
            text = title,
            style = AppTheme.typography.section,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp).padding(top = 6.dp, bottom = 8.dp),
        )
        content()
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.End).padding(end = 8.dp),
        ) {
            Text(dismissLabel, style = AppTheme.typography.button, color = colors.primary)
        }
    }
}

@Composable
private fun PickerRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = AppTheme.typography.subtitle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        SettingsRadio(selected)
    }
}

private data class AppEntry(val packageName: String, val label: String)

private fun loadLaunchableApps(context: Context): List<AppEntry> = runCatching {
    val packageManager = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        .mapNotNull { info ->
            val activity = info.activityInfo ?: return@mapNotNull null
            val packageName = activity.packageName ?: return@mapNotNull null
            val label = runCatching { info.loadLabel(packageManager).toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: packageName
            AppEntry(packageName, label)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}.getOrDefault(emptyList())

private const val SHIZUKU_REQUEST_CODE = 4201
private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
