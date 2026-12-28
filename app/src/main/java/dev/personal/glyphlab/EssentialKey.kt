package dev.personal.glyphlab

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import android.view.accessibility.AccessibilityManager
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

/** Gestures recognized on the Essential Key. */
internal enum class EssentialGesture(val label: String) {
    SINGLE("Single press"),
    DOUBLE("Double press"),
    LONG("Long press"),
}

/** Actions that can be assigned to an Essential Key gesture. */
internal enum class EssentialAction(val label: String) {
    DO_NOTHING("Do nothing"),
    LAUNCH_APP("Open an app"),
    OPEN_CAMERA("Open camera"),
    TORCH("Flashlight on / off"),
    RINGER("Ringer: sound / vibrate"),
    RINGER_CYCLE("Ringer: sound / vibrate / silent"),
    DND_TOGGLE("Do not disturb on / off"),
    SCREENSHOT("Take screenshot"),
    SHADE("Notification shade on / off"),
    QUICK_SETTINGS("Quick settings on / off"),
    ASSISTANT("Open assistant"),
    VOICE_RECORDER("Open voice recorder"),
    OPEN_WIFI_SETTINGS("Open Wi-Fi settings"),
    OPEN_BLUETOOTH_SETTINGS("Open Bluetooth settings"),
    OPEN_SOUND_SETTINGS("Open sound settings"),
    OPEN_DISPLAY_SETTINGS("Open display settings"),
    OPEN_BATTERY_SETTINGS("Open battery settings"),
    OPEN_ACCESSIBILITY_SETTINGS("Open accessibility settings"),
    BACK("Back"),
    HOME("Home"),
    RECENTS("Recent apps"),
    LOCK_SCREEN("Lock screen"),
    POWER_MENU("Power menu"),
    PLAY_PAUSE("Play / pause"),
    PREVIOUS_TRACK("Previous track"),
    NEXT_TRACK("Next track"),
    VOLUME_UP("Volume up"),
    VOLUME_DOWN("Volume down");

    /** Actions that do not require opening an unlocked screen. */
    val availableWhileLocked: Boolean
        get() = when (this) {
            DO_NOTHING, TORCH, RINGER, RINGER_CYCLE, DND_TOGGLE, SCREENSHOT,
            LOCK_SCREEN, POWER_MENU, PLAY_PAUSE,
            PREVIOUS_TRACK, NEXT_TRACK, VOLUME_UP, VOLUME_DOWN -> true
            else -> false
        }

    companion object {
        val lockedEntries: List<EssentialAction> = entries.filter { it.availableWhileLocked }

        fun fromStored(raw: String?): EssentialAction =
            entries.firstOrNull { it.name == raw } ?: DO_NOTHING
    }
}

/** Persisted Essential Key settings. */
internal class EssentialKeyStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** Scan code the service watches for. Keeps a previously learned code when one was saved. */
    val scanCode: Int
        get() = prefs.getInt(KEY_SCAN_CODE, DEFAULT_SCAN_CODE)

    fun action(gesture: EssentialGesture): EssentialAction =
        EssentialAction.fromStored(prefs.getString(actionKey(gesture), null))

    fun setAction(gesture: EssentialGesture, action: EssentialAction) {
        prefs.edit().putString(actionKey(gesture), action.name).apply()
    }

    fun appPackage(gesture: EssentialGesture): String? =
        prefs.getString(appKey(gesture), null)?.takeIf { it.isNotBlank() }

    fun setAppPackage(gesture: EssentialGesture, packageName: String) {
        prefs.edit().putString(appKey(gesture), packageName).apply()
    }

    var lockedActionsEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCKED_ACTIONS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_LOCKED_ACTIONS, value).apply()
        }

    fun lockedAction(gesture: EssentialGesture): EssentialAction {
        val raw = prefs.getString(lockedActionKey(gesture), null)
        val selected = if (raw == null) action(gesture) else EssentialAction.fromStored(raw)
        return selected.takeIf { it.availableWhileLocked } ?: EssentialAction.DO_NOTHING
    }

    fun setLockedAction(gesture: EssentialGesture, action: EssentialAction) {
        prefs.edit().putString(lockedActionKey(gesture), action.name).apply()
    }

    var waitingForDeveloperOptions: Boolean
        get() {
            val until = prefs.getLong(KEY_WAITING_FOR_DEVELOPER_OPTIONS_UNTIL, 0L)
            if (until > System.currentTimeMillis()) return true
            if (until != 0L) {
                prefs.edit().putLong(KEY_WAITING_FOR_DEVELOPER_OPTIONS_UNTIL, 0L).apply()
            }
            return false
        }
        set(value) {
            val until = if (value) {
                System.currentTimeMillis() + DEVELOPER_OPTIONS_WAIT_TIMEOUT_MS
            } else {
                0L
            }
            prefs.edit().putLong(KEY_WAITING_FOR_DEVELOPER_OPTIONS_UNTIL, until).apply()
        }

    var waitingForWirelessDebugging: Boolean
        get() {
            val until = prefs.getLong(KEY_WAITING_FOR_WIRELESS_DEBUGGING_UNTIL, 0L)
            if (until > System.currentTimeMillis()) return true
            if (until != 0L) {
                prefs.edit().putLong(KEY_WAITING_FOR_WIRELESS_DEBUGGING_UNTIL, 0L).apply()
            }
            return false
        }
        set(value) {
            val until = if (value) {
                System.currentTimeMillis() + WIRELESS_DEBUGGING_WAIT_TIMEOUT_MS
            } else {
                0L
            }
            prefs.edit().putLong(KEY_WAITING_FOR_WIRELESS_DEBUGGING_UNTIL, until).apply()
        }

    var waitingForAccessibility: Boolean
        get() {
            val until = prefs.getLong(KEY_WAITING_FOR_ACCESSIBILITY_UNTIL, 0L)
            if (until > System.currentTimeMillis()) return true
            if (until != 0L) {
                prefs.edit().putLong(KEY_WAITING_FOR_ACCESSIBILITY_UNTIL, 0L).apply()
            }
            return false
        }
        set(value) {
            val until = if (value) {
                System.currentTimeMillis() + ACCESSIBILITY_WAIT_TIMEOUT_MS
            } else {
                0L
            }
            prefs.edit().putLong(KEY_WAITING_FOR_ACCESSIBILITY_UNTIL, until).apply()
        }

    private fun actionKey(gesture: EssentialGesture) = "action_${gesture.name}"

    private fun appKey(gesture: EssentialGesture) = "app_${gesture.name}"

    private fun lockedActionKey(gesture: EssentialGesture) = "locked_action_${gesture.name}"

    companion object {
        const val FILE_NAME = "essential_key"
        const val DEFAULT_SCAN_CODE = 250
        private const val KEY_SCAN_CODE = "scan_code"
        private const val KEY_LOCKED_ACTIONS = "locked_actions"
        private const val KEY_WAITING_FOR_DEVELOPER_OPTIONS_UNTIL = "waiting_for_developer_options_until"
        private const val KEY_WAITING_FOR_WIRELESS_DEBUGGING_UNTIL = "waiting_for_wireless_debugging_until"
        private const val KEY_WAITING_FOR_ACCESSIBILITY_UNTIL = "waiting_for_accessibility_until"
        private const val DEVELOPER_OPTIONS_WAIT_TIMEOUT_MS = 5 * 60_000L
        private const val WIRELESS_DEBUGGING_WAIT_TIMEOUT_MS = 5 * 60_000L
        private const val ACCESSIBILITY_WAIT_TIMEOUT_MS = 5 * 60_000L
    }
}

/** True when Nothing Lab's Essential Key accessibility service is switched on in system settings. */
internal fun isEssentialKeyServiceEnabled(context: Context): Boolean {
    val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
    val expected = ComponentName(context, EssentialKeyService::class.java)
    val enabled = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .orEmpty()
    return enabled.any { info ->
        val service = info.resolveInfo?.serviceInfo ?: return@any false
        service.packageName == expected.packageName && service.name == expected.className
    }
}

/** True when Android allows changing the ringer to silent mode. */
internal fun hasDndAccess(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true

/** Nothing OS apps that handle the Essential Key at system level, alongside third-party remappers. */
internal data class DefaultKeyApp(val label: String, val packageName: String)

/** All Nothing OS apps that can handle the Essential Key. Kept for the fallback that turns off every key app. */
internal val allKeyApps = listOf(
    DefaultKeyApp("Essential Space", "com.nothing.ntessentialspace"),
    DefaultKeyApp("Essential Recorder", "com.nothing.ntessentialrecorder"),
    DefaultKeyApp("Essential Apps", "com.nothing.essentialapps"),
    DefaultKeyApp("Essential Intelligence", "com.nothing.essentialintelligence"),
)

/** Default target: only Essential Recorder blocks Nothing Lab's press actions. */
internal val defaultKeyApps = listOf(
    DefaultKeyApp("Essential Recorder", "com.nothing.ntessentialrecorder"),
)

internal enum class DefaultKeyAppState { ENABLED, DISABLED, MISSING }

internal fun defaultKeyAppState(context: Context, packageName: String): DefaultKeyAppState {
    val packageManager = context.packageManager
    return try {
        when (packageManager.getApplicationEnabledSetting(packageName)) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> DefaultKeyAppState.DISABLED
            else -> {
                val info = packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(
                        PackageManager.MATCH_DISABLED_COMPONENTS.toLong(),
                    ),
                )
                if (info.enabled) DefaultKeyAppState.ENABLED else DefaultKeyAppState.DISABLED
            }
        }
    } catch (_: PackageManager.NameNotFoundException) {
        DefaultKeyAppState.MISSING
    } catch (_: IllegalArgumentException) {
        DefaultKeyAppState.MISSING
    }
}

internal fun allKeyAppStates(context: Context): Map<String, DefaultKeyAppState> =
    allKeyApps.associate { it.packageName to defaultKeyAppState(context, it.packageName) }

internal enum class StockKeyAppOperation(val isDisable: Boolean) {
    DISABLE(true),
    DISABLE_ALL(true),
    RESTORE(false),
}

/** On models without Essential Recorder, the default action falls back to all installed key apps. */
private fun defaultDisableTargets(states: Map<String, DefaultKeyAppState>): List<DefaultKeyApp> {
    val installed = defaultKeyApps.filter { states[it.packageName] != DefaultKeyAppState.MISSING }
    return installed.ifEmpty { allKeyApps }
}

internal fun stockKeyAppsFor(
    operation: StockKeyAppOperation,
    states: Map<String, DefaultKeyAppState>,
): List<DefaultKeyApp> {
    val candidates = when (operation) {
        StockKeyAppOperation.DISABLE -> defaultDisableTargets(states)
        StockKeyAppOperation.DISABLE_ALL,
        StockKeyAppOperation.RESTORE -> allKeyApps
    }
    return candidates.filter { app ->
        when (operation) {
            StockKeyAppOperation.DISABLE,
            StockKeyAppOperation.DISABLE_ALL -> states[app.packageName] == DefaultKeyAppState.ENABLED
            StockKeyAppOperation.RESTORE -> states[app.packageName] == DefaultKeyAppState.DISABLED
        }
    }
}

internal fun stockKeyOperationCommand(
    operation: StockKeyAppOperation,
    apps: List<DefaultKeyApp>,
): String = apps.joinToString(" && ") { app ->
    if (operation.isDisable) {
        "pm disable-user --user 0 ${app.packageName}"
    } else {
        "pm enable --user 0 ${app.packageName}"
    }
}

/**
 * Turns Nothing OS's key handlers off or back on through Shizuku's shell identity.
 * Returns null on success, or a short reason when the change could not be completed.
 */
internal fun applyStockKeyAppOperation(
    context: Context,
    operation: StockKeyAppOperation,
): String? {
    if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return "Shizuku is not running"

    return try {
        val apps = stockKeyAppsFor(operation, allKeyAppStates(context))
        if (apps.isEmpty()) return null

        val command = stockKeyOperationCommand(operation, apps)
        val binder = Shizuku.getBinder() ?: return "Shizuku is not running"
        val service = IShizukuService.Stub.asInterface(binder) ?: return "Shizuku is unavailable"
        val process = service.newProcess(arrayOf("sh", "-c", command), null, null)
        val output = process.inputStream?.let { stream ->
            ParcelFileDescriptor.AutoCloseInputStream(stream).bufferedReader().use { it.readText() }
        }.orEmpty()
        val error = process.errorStream?.let { stream ->
            ParcelFileDescriptor.AutoCloseInputStream(stream).bufferedReader().use { it.readText() }
        }.orEmpty()
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            return (error.ifBlank { output }).trim()
                .lineSequence()
                .firstOrNull { it.isNotBlank() }
                ?.take(120)
                ?: "Command failed ($exitCode)"
        }

        val incomplete = stockKeyAppsFor(operation, allKeyAppStates(context)).isNotEmpty()
        if (incomplete) "Android did not change every Nothing OS Essential app" else null
    } catch (_: SecurityException) {
        "Shizuku access is missing"
    } catch (error: Throwable) {
        error.message?.takeIf { it.isNotBlank() } ?: "Shizuku could not run the command"
    }
}
