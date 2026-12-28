package dev.personal.glyphlab

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.phoenix.nothingwidget.ui.components.BackButton
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppTheme
import io.github.muntashirakon.adb.android.AdbMdns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.util.concurrent.atomic.AtomicBoolean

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
    var dndAccess by remember { mutableStateOf(hasDndAccess(context)) }
    var stockStates by remember { mutableStateOf(allKeyAppStates(context)) }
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
    var lockedActionsEnabled by remember { mutableStateOf(store.lockedActionsEnabled) }
    var lockedActions by remember {
        mutableStateOf(EssentialGesture.entries.associateWith { store.lockedAction(it) })
    }
    val appLabels by produceState<Map<String, String>>(
        initialValue = emptyMap(),
        key1 = appPackages,
    ) {
        value = withContext(Dispatchers.IO) {
            appPackages.values.filterNotNull().distinct()
                .associateWith { packageName -> appLabel(packageManager, packageName) }
        }
    }
    var actionPickerFor by remember { mutableStateOf<EssentialGesture?>(null) }
    var actionPickerLocked by remember { mutableStateOf(false) }
    var appPickerFor by remember { mutableStateOf<EssentialGesture?>(null) }
    val dndNeededActions = if (lockedActionsEnabled) {
        actions.values + lockedActions.values
    } else {
        actions.values
    }
    val needsDndAccess = dndNeededActions.any {
        it == EssentialAction.RINGER_CYCLE || it == EssentialAction.DND_TOGGLE
    }

    val stockInstalled = stockStates.values.any { it != DefaultKeyAppState.MISSING }
    val recorderInstalled = defaultKeyApps.any {
        stockStates[it.packageName] != DefaultKeyAppState.MISSING
    }
    val stockActive = stockKeyAppsFor(StockKeyAppOperation.DISABLE, stockStates).isNotEmpty()
    val stockAction = if (stockActive) StockKeyAppOperation.DISABLE else StockKeyAppOperation.RESTORE
    val canTurnOffAll = stockKeyAppsFor(StockKeyAppOperation.DISABLE_ALL, stockStates).isNotEmpty()
    val fullDisableApplied = allKeyApps.any { app ->
        defaultKeyApps.none { it.packageName == app.packageName } &&
            stockStates[app.packageName] == DefaultKeyAppState.DISABLED
    }

    fun openAccessibilitySettings() {
        store.waitingForAccessibility = true
        if (!launchActivity(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))) {
            store.waitingForAccessibility = false
            Toast.makeText(context, "Open Settings, then Accessibility.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openActionPicker(gesture: EssentialGesture, locked: Boolean) {
        accessOn = isEssentialKeyServiceEnabled(context)
        if (!accessOn) {
            Toast.makeText(
                context,
                "Essential Key access is off. Tap Accessibility access in Setup and enable Nothing Lab Essential Key.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        actionPickerLocked = locked
        actionPickerFor = gesture
    }

    fun openDndAccessSettings() {
        if (!launchActivity(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))) {
            Toast.makeText(context, "Open Settings, then Do Not Disturb access.", Toast.LENGTH_SHORT).show()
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
        dndAccess = hasDndAccess(context)
        stockStates = allKeyAppStates(context)
        if (store.waitingForAccessibility) {
            if (accessOn) {
                store.waitingForAccessibility = false
                Toast.makeText(
                    context.applicationContext,
                    "Accessibility access is on. Continue with the next step.",
                    Toast.LENGTH_LONG,
                ).show()
            } else {
                store.waitingForAccessibility = false
            }
        }
        onPauseOrDispose { }
    }

    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                accessOn = isEssentialKeyServiceEnabled(context)
            }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
            false,
            observer,
        )
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ACCESSIBILITY_ENABLED),
            false,
            observer,
        )
        onDispose {
            resolver.unregisterContentObserver(observer)
        }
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
        stockStates = allKeyAppStates(context)
        val message = when {
            error != null -> "Could not update Nothing OS Essential apps: $error"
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
                        subtitle = "Lets Nothing Lab detect key presses",
                        status = (if (accessOn) "On" else "Off") to accessOn,
                        onClick = { openAccessibilitySettings() },
                    )
                    if (needsDndAccess) {
                        SettingsRow(
                            title = "Do not disturb access",
                            subtitle = "Needed for silent mode and do not disturb",
                            status = (if (dndAccess) "On" else "Off") to dndAccess,
                            onClick = { openDndAccessSettings() },
                        )
                    }
                    if (stockInstalled) {
                        SettingsRow(
                            title = if (recorderInstalled) "Essential Recorder" else "Default key handler",
                            subtitle = when {
                                stockBusy -> "Updating Essential apps…"
                                stockActive -> "Turn off to use your custom actions."
                                fullDisableApplied -> "Tap to restore disabled Essential apps."
                                else -> "Tap to restore the default key action."
                            },
                            status = when {
                                stockBusy -> "Working" to true
                                stockActive -> "On" to false
                                else -> "Off" to true
                            },
                            onClick = if (stockBusy) null else {
                                { requestStockOp(stockAction) }
                            },
                        )
                    }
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
                            onClick = { openActionPicker(gesture, locked = false) },
                            trailing = {
                                Text(
                                    "Change",
                                    style = AppTheme.typography.button,
                                    color = if (accessOn) colors.primary else colors.textMuted,
                                )
                            },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.divider),
                    )
                    SettingsRow(
                        title = "Lock screen shortcuts",
                        subtitle = "Use a separate set of press actions",
                        trailing = {
                            SettingsSwitch(lockedActionsEnabled) { enabled ->
                                store.lockedActionsEnabled = enabled
                                lockedActionsEnabled = enabled
                                if (enabled) {
                                    lockedActions = EssentialGesture.entries.associateWith { store.lockedAction(it) }
                                }
                            }
                        },
                    )
                }

                if (lockedActionsEnabled) {
                    SettingsGroup("When locked") {
                        EssentialGesture.entries.forEach { gesture ->
                            SettingsRow(
                                title = gesture.label,
                                subtitle = actionSummary(
                                    action = lockedActions[gesture] ?: EssentialAction.DO_NOTHING,
                                    packageName = null,
                                    appLabels = appLabels,
                                ),
                                onClick = { openActionPicker(gesture, locked = true) },
                                trailing = {
                                Text(
                                    "Change",
                                    style = AppTheme.typography.button,
                                    color = if (accessOn) colors.primary else colors.textMuted,
                                )
                            },
                            )
                        }
                    }
                }

                if (stockInstalled && canTurnOffAll) {
                    SettingsGroup("Troubleshooting") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "If Essential screens still open, you can disable the entire suite. The apps stay installed.",
                                style = AppTheme.typography.category,
                                color = colors.textSecondary,
                            )
                            val fallbackShape = RoundedCornerShape(12.dp)
                            TextButton(
                                onClick = { requestStockOp(StockKeyAppOperation.DISABLE_ALL) },
                                enabled = !stockBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(fallbackShape)
                                    .background(colors.alert.copy(alpha = 0.08f))
                                    .border(1.dp, colors.alert.copy(alpha = 0.28f), fallbackShape),
                            ) {
                                Text(
                                    "Turn off all Essential apps",
                                    style = AppTheme.typography.button,
                                    color = colors.alert,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    actionPickerFor?.let { gesture ->
        val currentAction = if (actionPickerLocked) {
            lockedActions[gesture]
        } else {
            actions[gesture]
        } ?: EssentialAction.DO_NOTHING
        ChoiceDialog(
            title = if (actionPickerLocked) {
                "${gesture.label} action while locked"
            } else {
                "${gesture.label} action"
            },
            options = if (actionPickerLocked) EssentialAction.lockedEntries else EssentialAction.entries,
            selected = currentAction,
            label = { it.label },
            onDismiss = { actionPickerFor = null },
            onPick = { action ->
                if (action == EssentialAction.LAUNCH_APP) {
                    actionPickerFor = null
                    appPickerFor = gesture
                } else {
                    if (actionPickerLocked) {
                        store.setLockedAction(gesture, action)
                        lockedActions = lockedActions + (gesture to action)
                    } else {
                        store.setAction(gesture, action)
                        actions = actions + (gesture to action)
                    }
                    actionPickerFor = null
                    if ((action == EssentialAction.RINGER_CYCLE ||
                            action == EssentialAction.DND_TOGGLE) && !dndAccess
                    ) {
                        Toast.makeText(
                            context,
                            "Allow Do Not Disturb access in Setup to use this action.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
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
            onSwitchToAll = if (operation == StockKeyAppOperation.DISABLE) {
                { setupForOp = StockKeyAppOperation.DISABLE_ALL }
            } else {
                null
            },
        )
    }

    wirelessForOp?.let { operation ->
        OnDeviceKeySetupDialog(
            operation = operation,
            onDismiss = { wirelessForOp = null },
            onApplied = {
                wirelessForOp = null
                stockStates = allKeyAppStates(context)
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
                stockStates = allKeyAppStates(context)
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
    onSwitchToAll: (() -> Unit)?,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(24.dp)
    val canOpenShizuku = remember {
        runCatching { context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE) != null }
            .getOrDefault(false)
    }
    var showOtherWays by remember { mutableStateOf(false) }
    val appsToChange = remember(states, operation) {
        stockKeyAppsFor(operation, states)
    }
    val hasRecorder = defaultKeyApps.any {
        states[it.packageName] != DefaultKeyAppState.MISSING
    }
    val otherAppsOn = allKeyApps.any { app ->
        defaultKeyApps.none { it.packageName == app.packageName } &&
            states[app.packageName] == DefaultKeyAppState.ENABLED
    }
    val commands = remember(appsToChange, operation) {
        appsToChange.map { app ->
            if (operation.isDisable) {
                "adb shell pm disable-user --user 0 ${app.packageName}"
            } else {
                "adb shell pm enable --user 0 ${app.packageName}"
            }
        }
    }
    val overline = when (operation) {
        StockKeyAppOperation.DISABLE -> null
        StockKeyAppOperation.DISABLE_ALL -> "Fallback"
        StockKeyAppOperation.RESTORE -> "Restore"
    }
    val overlineColor = if (operation == StockKeyAppOperation.DISABLE_ALL) {
        colors.alert
    } else {
        colors.textMuted
    }
    val title = when (operation) {
        StockKeyAppOperation.DISABLE -> "Turn off Essential Recorder"
        StockKeyAppOperation.DISABLE_ALL -> "Turn off all Essential apps"
        StockKeyAppOperation.RESTORE -> "Turn Nothing OS Essential apps back on"
    }
    val body = when (operation) {
        StockKeyAppOperation.DISABLE -> if (hasRecorder) {
            "Essential Space, Essential Apps, and Essential Intelligence stay on.\nNothing is uninstalled."
        } else {
            "Turns off the Nothing OS Essential app that handles the Essential Key.\nNothing is uninstalled."
        }
        StockKeyAppOperation.DISABLE_ALL ->
            "Use this only if Nothing Essential screens still open after Essential Recorder is off. The apps stay installed."
        StockKeyAppOperation.RESTORE ->
            "Nothing Essential screens return when the key is pressed. Accessibility access stays on."
    }
    val listShape = RoundedCornerShape(14.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.divider, shape)
                .padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (overline != null) {
                    Text(
                        text = overline,
                        style = AppTheme.typography.tag.copy(fontWeight = FontWeight.SemiBold),
                        color = overlineColor,
                    )
                }
                Text(
                    text = title,
                    style = AppTheme.typography.section,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(body, style = AppTheme.typography.subtitle, color = colors.textSecondary)
            }

            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(listShape)
                        .background(colors.backgroundMuted)
                        .border(1.dp, colors.divider, listShape),
                ) {
                    allKeyApps.forEachIndexed { index, app ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.divider),
                            )
                        }
                        val state = states[app.packageName] ?: DefaultKeyAppState.MISSING
                        val installed = state != DefaultKeyAppState.MISSING
                        val appTarget = appsToChange.any { it.packageName == app.packageName }
                        val status = when {
                            !installed -> "Not installed"
                            operation == StockKeyAppOperation.RESTORE -> {
                                if (state == DefaultKeyAppState.DISABLED) "Will be turned on" else "Already on"
                            }
                            operation == StockKeyAppOperation.DISABLE_ALL -> {
                                if (state == DefaultKeyAppState.ENABLED) "Will be turned off" else "Already off"
                            }
                            appTarget -> "Will be turned off"
                            state == DefaultKeyAppState.DISABLED -> "Already off"
                            else -> "Stays on"
                        }
                        val labelColor = when {
                            !installed -> colors.textMuted
                            operation == StockKeyAppOperation.DISABLE && !appTarget -> colors.textSecondary
                            else -> colors.textPrimary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (installed) {
                                        Modifier.clickable(role = Role.Button) {
                                            if (!openPackageInfo(context, app.packageName)) {
                                                Toast.makeText(
                                                    context,
                                                    "Could not open App info.",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                app.label,
                                style = AppTheme.typography.subtitle.copy(fontWeight = FontWeight.Medium),
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                status,
                                style = AppTheme.typography.category.copy(
                                    fontWeight = if (appTarget) FontWeight.Medium else FontWeight.Normal,
                                ),
                                color = if (appTarget) colors.textPrimary else colors.textMuted,
                                maxLines = 1,
                            )
                            if (installed) {
                                Text(
                                    "›",
                                    style = AppTheme.typography.cardTitle,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                }

                if (appsToChange.isEmpty()) {
                    Text(
                        when (operation) {
                            StockKeyAppOperation.DISABLE -> if (hasRecorder) {
                                "Essential Recorder is already off."
                            } else {
                                "Nothing OS Essential apps are already off."
                            }
                            StockKeyAppOperation.DISABLE_ALL -> "All Essential apps are already off."
                            StockKeyAppOperation.RESTORE -> "All Essential apps are already on."
                        },
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PrimaryActionButton(
                            text = "Continue on this phone",
                            onClick = onUseWireless,
                            modifier = Modifier.weight(1.15f),
                        )
                        SecondaryActionButton(
                            text = if (showOtherWays) "Hide PC / laptop" else "Use PC / laptop",
                            onClick = { showOtherWays = !showOtherWays },
                            modifier = Modifier.weight(0.85f),
                            accent = false,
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
                                    Text("Open Shizuku", style = AppTheme.typography.button, color = colors.textSecondary)
                                }
                                TextButton(onClick = onTryAgain) {
                                    Text("Check again", style = AppTheme.typography.button, color = colors.textSecondary)
                                }
                            }
                        }
                        if (commands.isNotEmpty()) {
                            AdbCommands(commands)
                        }
                    }
                    if (operation == StockKeyAppOperation.DISABLE && onSwitchToAll != null && otherAppsOn) {
                        Text(
                            "If Nothing Essential screens still open after this step, use the full turn off:",
                            style = AppTheme.typography.category,
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        val fallbackShape = RoundedCornerShape(12.dp)
                        TextButton(
                            onClick = onSwitchToAll,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(fallbackShape)
                                .background(colors.alert.copy(alpha = 0.08f))
                                .border(1.dp, colors.alert.copy(alpha = 0.28f), fallbackShape),
                        ) {
                            Text(
                                "Turn off all Essential apps",
                                style = AppTheme.typography.button,
                                color = colors.alert,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Close", style = AppTheme.typography.button, color = colors.textSecondary)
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
    val store = remember { EssentialKeyStore(context) }
    val stage by OnDevicePairingSession.stage.collectAsState()
    val message by OnDevicePairingSession.message.collectAsState()
    val requiresCode by OnDevicePairingSession.requiresCode.collectAsState()
    val wirelessDebuggingDetected by OnDevicePairingSession.wirelessDebuggingOn.collectAsState()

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
    var wirelessDebuggingSetting by remember { mutableStateOf(areWirelessDebuggingEnabled(context)) }
    val wirelessDebuggingOn = wirelessDebuggingDetected || wirelessDebuggingSetting
    fun refreshPermissions() {
        localNetworkGranted = Build.VERSION.SDK_INT < 37 ||
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) ==
            PackageManager.PERMISSION_GRANTED
        notificationsGranted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        developerOptionsOn = areDeveloperOptionsEnabled(context)
        wirelessDebuggingSetting = areWirelessDebuggingEnabled(context)
        OnDevicePairingSession.updateWirelessDebugging(wirelessDebuggingSetting)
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
        if (store.waitingForDeveloperOptions) {
            if (areDeveloperOptionsEnabled(context)) {
                store.waitingForDeveloperOptions = false
                Toast.makeText(
                    context.applicationContext,
                    "Developer options is on. Continue with the next step.",
                    Toast.LENGTH_LONG,
                ).show()
            } else {
                store.waitingForDeveloperOptions = false
            }
        }
        if (store.waitingForWirelessDebugging) {
            if (areWirelessDebuggingEnabled(context)) {
                store.waitingForWirelessDebugging = false
                Toast.makeText(
                    context.applicationContext,
                    "Wireless debugging is on. Go back to Nothing Lab for the next instruction.",
                    Toast.LENGTH_LONG,
                ).show()
                if (OnDevicePairingSession.requiresCode.value) {
                    OnDevicePairingService.stop(context)
                }
            } else {
                store.waitingForWirelessDebugging = false
            }
        }
        onPauseOrDispose { }
    }
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val enabled = areDeveloperOptionsEnabled(context)
                developerOptionsOn = enabled
                if (!store.waitingForDeveloperOptions) return
                if (!enabled) return
                store.waitingForDeveloperOptions = false
                Toast.makeText(
                    context.applicationContext,
                    "Developer options is on. Go back to Nothing Lab for the next instruction.",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
            false,
            observer,
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val enabled = areWirelessDebuggingEnabled(context)
                wirelessDebuggingSetting = enabled
                OnDevicePairingSession.updateWirelessDebugging(enabled)
                if (!store.waitingForWirelessDebugging) return
                if (!enabled) return
                store.waitingForWirelessDebugging = false
                Toast.makeText(
                    context.applicationContext,
                    "Wireless debugging is on. Go back to Nothing Lab for the next instruction.",
                    Toast.LENGTH_LONG,
                ).show()
                if (OnDevicePairingSession.requiresCode.value) {
                    OnDevicePairingService.stop(context)
                }
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor("adb_wifi_enabled"),
            false,
            observer,
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    val permissionsReady = localNetworkGranted && notificationsGranted
    val inProgress = stage == OnDevicePairingStage.PAIRING ||
        stage == OnDevicePairingStage.CONNECTING ||
        stage == OnDevicePairingStage.APPLYING
    val title = when (operation) {
        StockKeyAppOperation.DISABLE -> "Turn off Essential Recorder"
        StockKeyAppOperation.DISABLE_ALL -> "Turn off all Essential apps"
        StockKeyAppOperation.RESTORE -> "Turn Nothing OS Essential apps back on"
    }
    val body = when (operation) {
        StockKeyAppOperation.DISABLE ->
            "Turn it off and enable accessibility access to use your press actions.\nNothing is uninstalled."
        StockKeyAppOperation.DISABLE_ALL ->
            "Use this only if Nothing Essential screens still open with Essential Recorder off. The apps stay installed."
        StockKeyAppOperation.RESTORE ->
            "Nothing Essential screens return when the key is pressed. Accessibility access stays on."
    }
    val showDeveloperStep = permissionsReady && !developerOptionsOn
    val showWirelessStep = permissionsReady && developerOptionsOn
    val pairingCodeReady = requiresCode &&
        stage != OnDevicePairingStage.IDLE &&
        stage != OnDevicePairingStage.WAITING
    val pairingStep = pairingCodeReady || (requiresCode && wirelessDebuggingOn)
    val wirelessPairedReady = !requiresCode && wirelessDebuggingOn
    val heading = when {
        !permissionsReady -> "Allow two permissions"
        showDeveloperStep -> "Turn on the developer option"
        showWirelessStep -> when {
            pairingCodeReady -> "Enter pairing code"
            pairingStep -> "Start pairing"
            wirelessPairedReady -> "Connecting to this phone"
            else -> "Turn on wireless debugging"
        }
        else -> title
    }
    val lead = when {
        !permissionsReady ->
            "Nearby devices finds Wireless debugging. Notifications shows the pairing prompt and result."
        showDeveloperStep || showWirelessStep -> null
        else -> body
    }
    val totalSteps = 3
    val currentStep = when {
        showDeveloperStep -> 1
        showWirelessStep -> if (pairingStep || wirelessPairedReady) 3 else 2
        else -> null
    }
    LaunchedEffect(permissionsReady, developerOptionsOn, wirelessDebuggingOn) {
        if (permissionsReady && developerOptionsOn && wirelessDebuggingOn && !requiresCode &&
            (OnDevicePairingSession.stage.value == OnDevicePairingStage.IDLE ||
                OnDevicePairingSession.stage.value == OnDevicePairingStage.WAITING)
        ) {
            OnDevicePairingService.start(context, operation, quiet = true)
        }
    }
    val dismiss = {
        OnDevicePairingService.stop(context)
        if (stage == OnDevicePairingStage.SUCCESS) onApplied() else onDismiss()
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BackButton(onClick = dismiss)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (currentStep != null) {
                        val progressColor = if (colors.isDark) {
                            Color(0xFFFFD54F)
                        } else {
                            Color(0xFFC98A00)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                "$currentStep of $totalSteps",
                                style = AppTheme.typography.cardTitle,
                                color = progressColor,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(totalSteps) { index ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 26.dp, height = 5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                if (index < currentStep) progressColor else colors.divider,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                    Text(heading, style = AppTheme.typography.title, color = colors.textPrimary)
                    if (lead != null) {
                        Text(lead, style = AppTheme.typography.subtitle, color = colors.textSecondary)
                    }
                }

                if (!permissionsReady) {
                    PrimaryActionButton(
                        text = "Allow access",
                        enabled = missingPermissions().isNotEmpty(),
                        onClick = {
                            val missing = missingPermissions()
                            if (missing.isNotEmpty()) permissionLauncher.launch(missing)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SecondaryActionButton(
                        text = "Open app settings",
                        onClick = { openAppSettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                        accent = false,
                    )
                    Text(
                        "If no prompt appears, allow both in app settings.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else if (!developerOptionsOn) {
                    SetupCard {
                        SetupStep(
                            number = 1,
                            title = "Open about phone",
                            text = "Tap the button below.",
                        )
                        SetupStep(
                            number = 2,
                            title = "Tap build number 7 times",
                            text = "Enter your screen lock if Android asks.",
                            showDividerAbove = true,
                        )
                        SetupStep(
                            number = 3,
                            title = "Return to Nothing Lab",
                            text = "The next step appears automatically.",
                            showDividerAbove = true,
                        )
                    }
                    PrimaryActionButton(
                        text = "Open about phone",
                        onClick = {
                            store.waitingForDeveloperOptions = true
                            if (openAboutPhone(context)) {
                                Toast.makeText(
                                    context,
                                    "Find About phone and tap Build number 7 times.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            } else {
                                store.waitingForDeveloperOptions = false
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
                    SetupCard {
                        if (pairingStep) {
                            SetupStep(
                                number = 3,
                                title = if (pairingCodeReady) "Enter pairing code" else "Start pairing",
                                text = if (pairingCodeReady) {
                                    "Reply to the Nothing Lab notification with the Wi-Fi pairing code."
                                } else {
                                    "Open Wireless debugging, then tap Pair device with pairing code."
                                },
                            )
                        } else if (wirelessPairedReady) {
                            SetupStep(
                                number = 3,
                                title = "Already paired",
                                text = "This phone is already paired with Nothing Lab.",
                            )
                        } else {
                            SetupStep(
                                number = 1,
                                title = "Open developer options",
                                text = "Tap Open Developer options below, then open Wireless debugging.",
                            )
                            SetupStep(
                                number = 2,
                                title = "Turn on wireless debugging",
                                text = if (requiresCode) {
                                    "Turn it on in Developer options."
                                } else {
                                    "Nothing Lab connects automatically. No pairing code is needed."
                                },
                                showDividerAbove = true,
                            )
                        }
                    }

                    when (stage) {
                        OnDevicePairingStage.READY -> Unit
                        OnDevicePairingStage.IDLE -> if (wirelessPairedReady) {
                            SetupStatusCard("Connecting to this phone...", showProgress = true)
                        }
                        OnDevicePairingStage.WAITING -> when {
                            message != null -> SetupStatusCard(message!!, isError = true)
                            showWirelessStep && wirelessPairedReady -> SetupStatusCard(
                                "Connecting to this phone...",
                                showProgress = true,
                            )
                            showWirelessStep && requiresCode && wirelessDebuggingOn -> SetupStatusCard(
                                "Wireless debugging is on.",
                            )
                        }
                        OnDevicePairingStage.PAIRING,
                        OnDevicePairingStage.CONNECTING,
                        OnDevicePairingStage.APPLYING -> SetupStatusCard(
                            text = when (stage) {
                                OnDevicePairingStage.PAIRING -> "Pairing with this phone..."
                                OnDevicePairingStage.CONNECTING -> "Finishing up on this phone..."
                                else -> when (operation) {
                                    StockKeyAppOperation.DISABLE -> "Turning off Essential Recorder..."
                                    StockKeyAppOperation.DISABLE_ALL -> "Turning off all Essential apps..."
                                    StockKeyAppOperation.RESTORE -> "Turning Nothing OS Essential apps back on..."
                                }
                            },
                            showProgress = true,
                        )
                        OnDevicePairingStage.FAILED -> SetupStatusCard(
                            message ?: "Couldn't finish setup. Try again.",
                            isError = true,
                        )
                        OnDevicePairingStage.CANCELLED -> SetupStatusCard(
                            "Pairing stopped. Open Developer options to try again.",
                        )
                        OnDevicePairingStage.SUCCESS -> SetupStatusCard(
                            stockKeyAppsResultMessage(operation),
                            isSuccess = true,
                        )
                    }

                    val hidePrimaryAction = inProgress ||
                        stage == OnDevicePairingStage.SUCCESS ||
                        (wirelessPairedReady &&
                            stage != OnDevicePairingStage.FAILED &&
                            stage != OnDevicePairingStage.CANCELLED)
                    if (!hidePrimaryAction) {
                    PrimaryActionButton(
                        text = when (stage) {
                            OnDevicePairingStage.FAILED,
                            OnDevicePairingStage.CANCELLED -> "Try again"
                            else -> "Open developer options"
                        },
                        onClick = {
                            OnDevicePairingService.start(context, operation, quiet = !requiresCode)
                            val waitsForWireless = !pairingStep && !wirelessDebuggingOn
                            if (waitsForWireless) {
                                store.waitingForWirelessDebugging = true
                            }
                            val hint = when {
                                pairingCodeReady -> "Pull down notifications to enter the code."
                                pairingStep -> "Open Wireless debugging, then tap Pair device with pairing code."
                                else -> "Opening Developer options. Enable Wireless debugging."
                            }
                            if (openDeveloperOptions(context)) {
                                Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
                            } else {
                                if (waitsForWireless) {
                                    store.waitingForWirelessDebugging = false
                                }
                                Toast.makeText(
                                    context,
                                    "Open Settings > System > Developer options > Wireless debugging.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    }
                }

                TextButton(
                    onClick = {
                        OnDevicePairingService.stop(context)
                        onUseManual()
                    },
                    enabled = !inProgress && stage != OnDevicePairingStage.SUCCESS,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        "Use split-screen setup instead",
                        style = AppTheme.typography.button,
                        color = colors.textSecondary,
                    )
                }

                if (permissionsReady && developerOptionsOn) {
                    Text(
                        "You can turn Wireless debugging and Developer options off after setup.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupCard(
    title: String? = null,
    description: String? = null,
    content: @Composable () -> Unit = {},
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider, shape)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (title != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = AppTheme.typography.section, color = colors.textPrimary)
                if (description != null) {
                    Text(description, style = AppTheme.typography.subtitle, color = colors.textSecondary)
                }
            }
        }
        content()
    }
}

@Composable
private fun SetupStatusCard(
    text: String,
    isError: Boolean = false,
    isSuccess: Boolean = false,
    showProgress: Boolean = false,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val successColor = if (colors.isDark) Color(0xFF83D9A9) else Color(0xFF167A45)
    val accent = when {
        isError -> colors.alert
        isSuccess -> successColor
        else -> colors.textSecondary
    }
    val container = when {
        isError -> colors.alert.copy(alpha = 0.08f)
        isSuccess -> successColor.copy(alpha = 0.10f)
        else -> colors.backgroundMuted
    }
    val border = when {
        isError -> colors.alert.copy(alpha = 0.28f)
        isSuccess -> successColor.copy(alpha = 0.28f)
        else -> colors.divider
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container)
            .border(1.dp, border, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showProgress) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = colors.primary,
                strokeWidth = 2.dp,
            )
        }
        Text(
            text,
            style = AppTheme.typography.subtitle,
            color = accent,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    text: String,
    showDividerAbove: Boolean = false,
) {
    val colors = AppTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showDividerAbove) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .height(1.dp)
                    .background(colors.divider),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Step $number",
                    style = AppTheme.typography.tag.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(title, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Text(text, style = AppTheme.typography.subtitle, color = colors.textSecondary)
            }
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
        StockKeyAppOperation.DISABLE -> "Turn off Essential Recorder"
        StockKeyAppOperation.DISABLE_ALL -> "Turn off all Essential apps"
        StockKeyAppOperation.RESTORE -> "Turn Nothing OS Essential apps back on"
    }
    val body = when (operation) {
        StockKeyAppOperation.DISABLE ->
            "Uses this phone's Wireless debugging. Keep Wi-Fi on.\nNothing is uninstalled."
        StockKeyAppOperation.DISABLE_ALL ->
            "Uses this phone's Wireless debugging to turn off every Essential app. Keep Wi-Fi on.\nNothing is uninstalled."
        StockKeyAppOperation.RESTORE ->
            "Uses this phone's Wireless debugging. Keep Wi-Fi on."
    }

    fun pair() {
        if (busy) return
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
        if (busy) return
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
        val discoveryActive = AtomicBoolean(true)
        if (!localNetworkGranted) {
            onDispose { }
        } else if (paired) {
            val discovery = AdbMdns(
                context.applicationContext,
                AdbMdns.SERVICE_TYPE_TLS_CONNECT,
            ) { _, port ->
                if (port > 0) {
                    scope.launch {
                        if (!discoveryActive.get()) return@launch
                        val value = port.toString()
                        connectPort = value
                        lastDetectedConnectPort = value
                        connectPortDetected = true
                    }
                }
            }
            discovery.start()
            onDispose {
                discoveryActive.set(false)
                discovery.stop()
            }
        } else {
            val discovery = AdbMdns(
                context.applicationContext,
                AdbMdns.SERVICE_TYPE_TLS_PAIRING,
            ) { _, port ->
                if (port > 0) {
                    scope.launch {
                        if (!discoveryActive.get()) return@launch
                        pairingPort = port.toString()
                    }
                }
            }
            discovery.start()
            onDispose {
                discoveryActive.set(false)
                discovery.stop()
            }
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
                        Text("Already paired? Continue", style = AppTheme.typography.button, color = colors.textSecondary)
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
                            operation == StockKeyAppOperation.DISABLE_ALL -> "Connect and turn off all"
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
                        Text("Pair again", style = AppTheme.typography.button, color = colors.textSecondary)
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
                        Text("Allow port detection", style = AppTheme.typography.button, color = colors.textSecondary)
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
        OnDeviceAdbException("Could not update Nothing OS Essential apps.")
    }
}

private fun launchActivity(context: Context, intent: Intent): Boolean =
    runCatching {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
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

private fun areWirelessDebuggingEnabled(context: Context): Boolean =
    Settings.Global.getInt(
        context.contentResolver,
        "adb_wifi_enabled",
        0,
    ) != 0

private fun openAppSettings(context: Context): Boolean =
    openPackageInfo(context, context.packageName)

private fun openPackageInfo(context: Context, packageName: String): Boolean =
    launchActivity(
        context,
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )

private fun stockKeyAppsResultMessage(operation: StockKeyAppOperation): String = when (operation) {
    StockKeyAppOperation.DISABLE -> "The default key handler is off."
    StockKeyAppOperation.DISABLE_ALL -> "All Nothing OS Essential apps are off."
    StockKeyAppOperation.RESTORE -> "Nothing OS Essential apps are back on."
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
private fun AdbCommands(commands: List<String>) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val text = commands.joinToString("\n")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "From a computer with ADB",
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
            Text("Copy commands", style = AppTheme.typography.button, color = colors.textSecondary)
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
    var query by remember { mutableStateOf("") }
    val filteredOptions = options.filter { label(it).contains(query.trim(), ignoreCase = true) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PickerCard(title = title, onDismiss = onDismiss) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search actions") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            )
            if (filteredOptions.isEmpty()) {
                Text(
                    "No matching actions",
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
            LazyColumn(modifier = Modifier.heightIn(max = 430.dp)) {
                items(filteredOptions) { option ->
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
            Text(dismissLabel, style = AppTheme.typography.button, color = colors.textSecondary)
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
