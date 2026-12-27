package dev.personal.glyphlab

import android.accessibilityservice.AccessibilityServiceInfo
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
    OPEN_CAMERA("Open camera"),
    TORCH("Flashlight on / off"),
    RINGER("Ringer: sound / vibrate"),
    SCREENSHOT("Take screenshot"),
    SHADE("Notification shade"),
    QUICK_SETTINGS("Quick settings"),
    BACK("Back"),
    HOME("Home"),
    RECENTS("Recent apps"),
    SPLIT_SCREEN("Split screen"),
    LOCK_SCREEN("Lock screen"),
    POWER_MENU("Power menu"),
    PLAY_PAUSE("Play / pause"),
    NEXT_TRACK("Next track"),
    LAUNCH_APP("Open an app");

    companion object {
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

    private fun actionKey(gesture: EssentialGesture) = "action_${gesture.name}"

    private fun appKey(gesture: EssentialGesture) = "app_${gesture.name}"

    companion object {
        const val FILE_NAME = "essential_key"
        const val DEFAULT_SCAN_CODE = 250
        private const val KEY_SCAN_CODE = "scan_code"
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

/** Nothing OS apps that handle the Essential Key at system level, alongside third-party remappers. */
internal data class DefaultKeyApp(val label: String, val packageName: String)

internal val defaultKeyApps = listOf(
    DefaultKeyApp("Essential Space", "com.nothing.ntessentialspace"),
    DefaultKeyApp("Essential Recorder", "com.nothing.ntessentialrecorder"),
    DefaultKeyApp("Essential Apps", "com.nothing.essentialapps"),
    DefaultKeyApp("Essential Intelligence", "com.nothing.essentialintelligence"),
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

internal fun defaultKeyAppStates(context: Context): Map<String, DefaultKeyAppState> =
    defaultKeyApps.associate { it.packageName to defaultKeyAppState(context, it.packageName) }

internal enum class StockKeyAppOperation { DISABLE, RESTORE }

internal fun stockKeyAppsFor(
    operation: StockKeyAppOperation,
    states: Map<String, DefaultKeyAppState>,
): List<DefaultKeyApp> = defaultKeyApps.filter { app ->
    when (operation) {
        StockKeyAppOperation.DISABLE -> states[app.packageName] == DefaultKeyAppState.ENABLED
        StockKeyAppOperation.RESTORE -> states[app.packageName] == DefaultKeyAppState.DISABLED
    }
}

internal fun stockKeyOperationCommand(
    operation: StockKeyAppOperation,
    apps: List<DefaultKeyApp>,
): String = apps.joinToString(" && ") { app ->
    when (operation) {
        StockKeyAppOperation.DISABLE -> "pm disable-user --user 0 ${app.packageName}"
        StockKeyAppOperation.RESTORE -> "pm enable --user 0 ${app.packageName}"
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
        val apps = stockKeyAppsFor(operation, defaultKeyAppStates(context))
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

        val incomplete = stockKeyAppsFor(operation, defaultKeyAppStates(context)).isNotEmpty()
        if (incomplete) "Android did not change every Nothing OS key app" else null
    } catch (_: SecurityException) {
        "Shizuku access is missing"
    } catch (error: Throwable) {
        error.message?.takeIf { it.isNotBlank() } ?: "Shizuku could not run the command"
    }
}
