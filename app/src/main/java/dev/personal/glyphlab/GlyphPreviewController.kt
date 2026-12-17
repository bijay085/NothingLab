package dev.personal.glyphlab

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.nothing.ketchum.GlyphMatrixManager
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.widgets.utility.GlyphListWidget
import com.phoenix.nothingwidget.widgets.utility.GlyphStatusWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State holder for Glyph selection, foreground preview/display and personal Glyph imports.
 * Extracted from [NothingLabActivity] so the Activity only wires lifecycle and widgets.
 */
internal class GlyphPreviewController(
    private val activity: ComponentActivity,
    private val toast: (String) -> Unit,
) {
    // Read lazily: controllers are constructed as Activity fields before attach().
    private val appContext get() = activity.applicationContext
    private val store by lazy { PatternStore(appContext) }

    private var manager: GlyphMatrixManager? = null
    var connected by mutableStateOf(false)
    private var registeredPhone3 = false
    private var observingGlyphSetting = false
    private var ownsForegroundPreview = false
    var glyphEnabled by mutableStateOf<Boolean?>(null)
    var alwaysOnActive by mutableStateOf<Boolean?>(null)
    var notificationAccessEnabled by mutableStateOf(false)
    var selectedId by mutableStateOf("custom")
    private var customPattern by mutableStateOf(PixelPattern.blank())
    private var importingAnimation = false
    var customAnimationRevision by mutableIntStateOf(0)
    private var animationLoad: Job? = null
    private var activeAnimationId: String? = null
    private var animationPlayer: GlyphAnimationPlayer? = null
    private val animationHandler = Handler(Looper.getMainLooper())
    private val animationTick = object : Runnable {
        override fun run() {
            if (!connected) return
            val id = previewPatternId ?: selectedId
            if (GlyphAnimationCatalog.find(id) == null) return
            displayOnPhone()
        }
    }

    // Preview shows a specific design on the live channel without touching the real selection.
    // Null means "show whatever is actually selected"; set means "show this instead, for now".
    private var previewPatternId by mutableStateOf<String?>(null)

    // A fresh preview auto-reverts after PREVIEW_DURATION_MS; one already running just keeps going.
    private val previewAutoStopHandler = Handler(Looper.getMainLooper())
    private var previewAutoStopRunnable: Runnable? = null
    private val glyphSettingObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshGlyphEnabled()
        }
    }

    private val previewPreferences = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (manager != null &&
            (key == PatternStore.KEY_NOTIFICATION_ID || key == PatternStore.KEY_NOTIFICATION_UNTIL) &&
            alwaysOnActive == true && store.activeNotificationId() != null
        ) {
            stopLive(updateStatus = false)
            updateStatus("Preview stopped for an incoming notification.")
        }
    }

    var statusText by mutableStateOf("Choose a design, then preview it on the rear Glyph.")

    private val jsonPicker = activity.registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        activity.lifecycleScope.launch {
            importCustomAnimation {
                appContext.contentResolver.openInputStream(uri)?.use {
                    val bytes = it.readNBytes(GlyphAnimationJson.MAX_IMPORT_BYTES + 1)
                    require(bytes.size <= GlyphAnimationJson.MAX_IMPORT_BYTES) { "The JSON file is too large" }
                    bytes.toString(Charsets.UTF_8)
                } ?: throw IllegalArgumentException("The selected file could not be read")
            }
        }
    }

    private val callback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val current = manager ?: return
            try {
                registeredPhone3 = GlyphDevice.isPhone3(store)
                if (!current.register(GlyphDevice.registerId(registeredPhone3))) {
                    stopLive(updateStatus = false)
                    updateStatus("Glyph Matrix access was rejected by the phone")
                    toast("Glyph Matrix access was rejected by the phone")
                    return
                }
                connected = true
                displayOnPhone()
            } catch (e: Exception) {
                Log.e(TAG, "Cannot register live Glyph display", e)
                stopLive(updateStatus = false)
                updateStatus("Glyph connection failed: ${e.javaClass.simpleName}")
                toast("Glyph connection failed: ${e.javaClass.simpleName}")
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            if (manager == null) return
            stopLive(updateStatus = false)
            updateStatus("Glyph Matrix disconnected")
            toast("Glyph Matrix disconnected")
        }
    }

    fun onCreate() {
        selectedId = store.selectedId
        customPattern = store.custom()
    }

    fun onStart() {
        store.preferences.registerOnSharedPreferenceChangeListener(previewPreferences)
        observingGlyphSetting = runCatching {
            activity.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(GLYPH_ENABLED_SETTING),
                false,
                glyphSettingObserver,
            )
        }.onFailure { Log.w(TAG, "Could not observe Glyph Interface state", it) }.isSuccess
    }

    fun onResume() {
        refreshGlyphEnabled()
        alwaysOnActive = readAlwaysOnActive()
        notificationAccessEnabled = hasNotificationAccess()
        selectedId = store.selectedId
        customPattern = store.custom()
        GlyphStatusWidget.refresh(appContext)
    }

    fun onStop() {
        store.preferences.unregisterOnSharedPreferenceChangeListener(previewPreferences)
        if (observingGlyphSetting) {
            activity.contentResolver.unregisterContentObserver(glyphSettingObserver)
            observingGlyphSetting = false
        }
        stopLive(updateStatus = false)
    }

    private fun schedulePreviewAutoStop() {
        cancelPreviewAutoStop()
        val runnable = Runnable { stopLive() }
        previewAutoStopRunnable = runnable
        previewAutoStopHandler.postDelayed(runnable, PREVIEW_DURATION_MS)
    }

    private fun cancelPreviewAutoStop() {
        previewAutoStopRunnable?.let { previewAutoStopHandler.removeCallbacks(it) }
        previewAutoStopRunnable = null
    }

    fun previewDesign(id: String) {
        if (!GlyphAnimationCatalog.isAvailable(id, GlyphDevice.isPhone3(store)) ||
            (id == "custom_animation" && store.selectedId != id)
        ) {
            updateStatus("This Glyph is unavailable for the selected phone model.")
            return
        }
        refreshGlyphEnabled()
        if (glyphEnabled != true) {
            updateStatus(glyphDisabledMessage())
            return
        }
        if (alwaysOnActive == true && store.activeNotificationId() != null) {
            updateStatus("A notification Glyph is active. Preview is available when it ends.")
            return
        }
        if (alwaysOnActive != true && !connected) {
            updateStatus("Enable Nothing Lab in Always-on Glyph settings to preview this design.")
            toast("Open Glyph settings to enable preview")
            openToySettings()
            return
        }
        if (!ownsForegroundPreview && store.foregroundPreviewActive) {
            updateStatus("Another Glyph preview is already open.")
            return
        }
        previewPatternId = id
        updateStatus("Preparing Glyph preview?")
        schedulePreviewAutoStop()
        startDirectPreview()
    }

    fun clearGlyph() {
        stopLive(updateStatus = false)
        val blank = PixelPattern.blank()
        store.saveCustom(blank)
        customPattern = blank
        selectedId = "custom"
        refreshGlyphPreviewWidgets()
        updateStatus("Glyph cleared.")
        toast("Glyph cleared")
    }

    private fun startDirectPreview() {
        if (!ownsForegroundPreview) {
            ownsForegroundPreview = true
            // This main-thread update gives Always-on a chance to unbind the shared SDK instance first.
            store.foregroundPreviewActive = true
        }
        if (manager == null) {
            try {
                manager = GlyphMatrixManager.getInstance(appContext)
                manager?.init(callback)
            } catch (e: Exception) {
                Log.e(TAG, "Could not initialize foreground Glyph preview", e)
                stopLive(updateStatus = false)
                updateStatus("Could not start Glyph preview: ${e.javaClass.simpleName}")
                toast("Could not start Glyph preview")
            }
        } else if (connected) {
            displayOnPhone()
        }
    }

    fun openGlyphJsonPicker() {
        jsonPicker.launch(arrayOf("application/json", "text/plain"))
    }

    suspend fun importCustomAnimation(readJson: () -> String): Boolean {
        if (importingAnimation) return false
        importingAnimation = true
        try {
            val imported = withContext(Dispatchers.IO) {
                val json = readJson()
                store.saveCustomAnimation(json.trim(), GlyphAnimationJson.parseImport(json))
            }
            val entry = imported.entry
            val selected = store.activePersonalAnimationId == entry.id && store.selectedId == "custom_animation"
            if (selected) {
                stopLive(updateStatus = false)
                selectedId = "custom_animation"
            }
            customAnimationRevision++
            val message = when {
                !imported.added && selected -> "Selected ${entry.name}, already in My Glyphs."
                !imported.added -> "${entry.name} is already in My Glyphs."
                selected -> "Imported and selected ${entry.name}."
                else -> "Saved ${entry.name} for ${if (entry.phone3) "Phone (3)" else "Phone (4a) Pro"}."
            }
            updateStatus(message)
            toast(message)
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Invalid custom Glyph JSON", e)
            updateStatus("Invalid Glyph JSON: " + (e.message ?: e.javaClass.simpleName))
            toast("Invalid Glyph JSON: " + (e.message ?: "unsupported format"))
            return false
        } finally {
            importingAnimation = false
        }
    }

    suspend fun usePersonalAnimation(id: String) {
        val entry = withContext(Dispatchers.IO) { store.selectPersonalAnimation(id) }
        stopLive(updateStatus = false)
        selectedId = "custom_animation"
        customAnimationRevision++
        refreshGlyphPreviewWidgets()
        updateStatus("Selected ${entry.name}.")
    }

    suspend fun removePersonalAnimation(id: String) {
        val wasSelected = selectedId == "custom_animation" && store.activePersonalAnimationId == id
        withContext(Dispatchers.IO) { store.removePersonalAnimation(id) }
        if (wasSelected) stopLive(updateStatus = false)
        selectedId = store.selectedId
        customAnimationRevision++
        refreshGlyphPreviewWidgets()
    }

    @Composable
    fun selectedPattern(): PixelPattern {
        val id = selectedId
        if (id == "custom") return customPattern
        if (GlyphAnimationCatalog.find(id) == null) return GlyphPatterns.build(id)
        val phone3 = GlyphDevice.isPhone3(store)
        return key(id, phone3, customAnimationRevision) {
            val cached = remember { GlyphAnimationCatalog.cachedPreview(id, phone3)?.pattern }
            val pattern by produceState(cached ?: PixelPattern.blank()) {
                if (cached == null) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { GlyphAnimationCatalog.previewPattern(appContext, id) }
                            .getOrDefault(PixelPattern.blank())
                    }
                }
            }
            pattern
        }
    }

    fun selectPattern(id: String) {
        if (!GlyphAnimationCatalog.isAvailable(id, GlyphDevice.isPhone3(store))) {
            updateStatus("This Glyph is unavailable for the selected phone model.")
            return
        }
        val title = GlyphPatterns.entry(id).title
        store.selectedId = id
        selectedId = id
        refreshGlyphPreviewWidgets()
        refreshGlyphEnabled()
        val canShowLive = glyphEnabled == true &&
            (alwaysOnActive == true || connected) &&
            !(alwaysOnActive == true && store.activeNotificationId() != null) &&
            (ownsForegroundPreview || !store.foregroundPreviewActive)
        if (canShowLive) {
            // Activating is not just saving the default: keep the existing foreground connection
            // (or open one) on the new selection instead of tearing it down like a preview stop.
            cancelPreviewAutoStop()
            previewPatternId = null
            startDirectPreview()
            if (!ownsForegroundPreview) return
        } else {
            stopLive(updateStatus = false)
        }
        val message = if (canShowLive) "\"$title\" is active on the rear Glyph."
            else if (alwaysOnActive == true) "\"$title\" selected as your default Glyph."
            else "\"$title\" saved. Turn on the Always-on Glyph Toy to show it."
        // The Glyph library already shows the "activated / Undo" snackbar, so don't
        // stack a second system toast over the bottom bar for the same action.
        updateStatus(message)
    }

    private fun refreshGlyphPreviewWidgets() {
        launchWidgetWork(TAG) {
            GlyphListWidget.refresh(appContext)
            GlyphStatusWidget.refresh(appContext)
        }
    }

    private fun displayOnPhone() {
        val current = manager ?: return
        if (!connected) return
        if (glyphEnabled != true || registeredPhone3 != GlyphDevice.isPhone3(store)) {
            stopLive(updateStatus = false)
            updateStatus(if (glyphEnabled != true) glyphDisabledMessage() else "Phone model changed. Start the preview again.")
            return
        }
        try {
            val activeId = previewPatternId ?: selectedId
            val animation = GlyphAnimationCatalog.find(activeId)
            val title = GlyphPatterns.entry(activeId).title
            if (animation != null) {
                if (activeAnimationId != activeId) {
                    animationLoad?.cancel()
                    animationHandler.removeCallbacks(animationTick)
                    activeAnimationId = activeId
                    animationPlayer = null
                    animationLoad = activity.lifecycleScope.launch {
                        try {
                            val loaded = withContext(Dispatchers.IO) {
                                GlyphAnimationCatalog.load(appContext, activeId)
                            }
                            if (!connected || (previewPatternId ?: selectedId) != activeId) {
                                activeAnimationId = null
                                return@launch
                            }
                            animationPlayer = GlyphAnimationPlayer(loaded)
                            displayOnPhone()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            stopLive(updateStatus = false)
                            Log.e(TAG, "Cannot load Glyph animation", e)
                            updateStatus("Failed to load '$title': " + (e.message ?: e.javaClass.simpleName))
                        }
                    }
                    return
                }
                val player = animationPlayer ?: return
                val frame = player.frameAt(SystemClock.elapsedRealtime())
                val sdkFrame = GlyphRenderer.animationFrame(frame, store)
                if (sdkFrame == null) {
                    stopLive(updateStatus = false)
                    updateStatus("This animation is unavailable for the active phone model.")
                    return
                }
                current.setAppMatrixFrame(sdkFrame)
                animationHandler.removeCallbacks(animationTick)
                if (!player.isStatic) {
                    animationHandler.postDelayed(animationTick, player.millisUntilNextFrame(SystemClock.elapsedRealtime()))
                }
            } else {
                animationLoad?.cancel()
                animationHandler.removeCallbacks(animationTick)
                activeAnimationId = null
                animationPlayer = null
                val pattern = if (activeId == "custom") customPattern else GlyphPatterns.build(activeId, appContext)
                GlyphRenderer.sendFromActivity(current, pattern, store)
            }
            updateStatus(
                if (previewAutoStopRunnable != null) {
                    "Previewing '$title' • stops automatically in 10 seconds."
                } else {
                    "'$title' is active on the rear Glyph."
                },
            )
        } catch (e: Exception) {
            Log.e(TAG, "Cannot send live frame", e)
            stopLive(updateStatus = false)
            updateStatus("Failed to send pattern: ${e.javaClass.simpleName}")
            toast("Failed to send pattern: ${e.javaClass.simpleName}")
        }
    }

    fun stopLive(updateStatus: Boolean = true) {
        cancelPreviewAutoStop()
        previewPatternId = null
        animationLoad?.cancel()
        animationHandler.removeCallbacks(animationTick)
        activeAnimationId = null
        animationPlayer = null
        val current = manager
        manager = null
        connected = false
        if (current != null) {
            runCatching { current.closeAppMatrix() }
                .onFailure { Log.w(TAG, "Failed to close live preview", it) }
            runCatching { current.unInit() }
                .onFailure { Log.w(TAG, "Failed to disconnect live preview", it) }
        }
        if (ownsForegroundPreview) {
            ownsForegroundPreview = false
            store.foregroundPreviewActive = false
        }
        if (updateStatus) {
            updateStatus("Preview stopped")
            toast("Preview stopped")
        }
    }

    fun openToySettings() {
        try {
            activity.startActivity(Intent().setComponent(ComponentName(
                "com.nothing.thirdparty",
                "com.nothing.thirdparty.matrix.toys.manager.AodToySelectActivity",
            )))
        } catch (_: Exception) {
            try {
                activity.startActivity(Intent().setComponent(ComponentName(
                    "com.nothing.thirdparty",
                    "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity",
                )))
            } catch (_: Exception) {
                updateStatus("Open Glyph Interface > Always-on Glyph Toy and choose Personal Glyph Lab.")
                try {
                    activity.startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (ignored: Exception) {
                    Log.w(TAG, "Could not launch Settings", ignored)
                }
            }
        }
    }

    private fun refreshGlyphEnabled() {
        glyphEnabled = isGlyphEnabled()
        if (glyphEnabled != true && manager != null) {
            stopLive(updateStatus = false)
            updateStatus(glyphDisabledMessage())
        }
    }

    private fun glyphDisabledMessage(): String = if (glyphEnabled == false) {
        "Glyph Interface is off. Enable it in system settings first."
    } else {
        "Could not verify Glyph Interface status. Check system settings first."
    }

    private fun isGlyphEnabled(): Boolean? = try {
        Settings.Global.getInt(activity.contentResolver, GLYPH_ENABLED_SETTING) != 0
    } catch (e: Exception) {
        Log.w(TAG, "Could not read Glyph Interface state", e)
        null
    }

    private fun readAlwaysOnActive(): Boolean? {
        val selected = try {
            activity.contentResolver.query(
                "content://com.nothing.glyphtoyprovider/active_aod_toy_name".toUri(),
                null,
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst() || cursor.columnCount == 0) return@use false
                // Nothing OS exposes the active toy's label here, not its package name.
                // Match both forms because the provider varies by Nothing OS version.
                val packageMarker = appContext.packageName
                val labelMarkers = listOf("Personal Glyph Lab", "Nothing Lab")
                (0 until cursor.columnCount).any { column ->
                    val value = cursor.getString(column).orEmpty()
                    value.contains(packageMarker, ignoreCase = true) ||
                        labelMarkers.any { marker -> value.contains(marker, ignoreCase = true) }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read active Always-on Glyph Toy", e)
            return null
        } ?: return null

        val enabled = try {
            Settings.System.getInt(activity.contentResolver, TOY_AOD_SWITCH_SETTING) != 0
        } catch (e: Exception) {
            Log.w(TAG, "Could not read Always-on Glyph Toy switch", e)
            return null
        }
        return selected && enabled
    }

    fun notificationEnabled(id: String): Boolean = store.notificationAlertsEnabled(id)

    fun updateNotificationEnabled(id: String, enabled: Boolean) {
        store.setNotificationAlertsEnabled(id, enabled)
        GlyphStatusWidget.refresh(appContext)
        val title = if (GlyphPatterns.isSelectable(id)) GlyphPatterns.entry(id).title else "Notification"
        updateStatus(
            when {
                !enabled -> "$title alerts disabled."
                notificationAccessEnabled -> "$title alerts enabled."
                else -> "$title alerts saved, but they won't fire until Notification access is allowed."
            },
        )
    }

    fun updateAllNotificationsEnabled(ids: Collection<String>, enabled: Boolean) {
        store.setNotificationAlertsEnabled(ids, enabled)
        GlyphStatusWidget.refresh(appContext)
        val verb = if (enabled) "enabled" else "disabled"
        updateStatus(
            if (enabled && !notificationAccessEnabled) {
                "${ids.size} notification alerts saved, but they won't fire until Notification access is allowed."
            } else {
                "${ids.size} notification alerts $verb."
            },
        )
    }

    private fun hasNotificationAccess(): Boolean = try {
        activity.getSystemService(NotificationManager::class.java)
            ?.isNotificationListenerAccessGranted(
                ComponentName(activity, GlyphNotificationService::class.java),
            ) == true
    } catch (e: Exception) {
        Log.w(TAG, "Could not read notification access state", e)
        false
    }

    /** Opens straight to this app's "Allow notification access" toggle; falls back to the list. */
    fun openNotificationSettings() {
        try {
            activity.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(activity, GlyphNotificationService::class.java).flattenToString(),
                ),
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not open notification access details", e)
            try {
                activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (e2: Exception) {
                Log.w(TAG, "Could not open notification access settings", e2)
                toast("Open Settings > Special app access > Notification access")
            }
        }
    }

    /** Opens Nothing's own Glyph page; falls back to the main Settings screen on other builds. */
    fun openGlyphSettings() {
        try {
            activity.startActivity(Intent().setComponent(ComponentName("com.nothing.glyph", "com.nothing.glyph.MainActivity")))
            updateStatus("Tap the gear at the top right, switch Glyph Interface on, then come back.")
        } catch (e: Exception) {
            Log.w(TAG, "Could not open the Glyph page, using system settings", e)
            try {
                activity.startActivity(Intent(Settings.ACTION_SETTINGS))
                updateStatus("Open Glyph Interface in Settings and switch it on.")
            } catch (e2: Exception) {
                Log.w(TAG, "Could not open system settings", e2)
                updateStatus("Enable Glyph Interface in the phone's system settings.")
            }
        }
    }

    private fun updateStatus(value: String) {
        activity.runOnUiThread { statusText = value }
    }

    private companion object {
        const val TAG = "NothingLab"
        const val PREVIEW_DURATION_MS = 10_000L
        const val GLYPH_ENABLED_SETTING = "led_effect_enable"
        const val TOY_AOD_SWITCH_SETTING = "toy_aod_switch"
    }
}
