package dev.personal.glyphlab

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.widgets.calendar.CalendarAgendaRenderer
import com.phoenix.nothingwidget.widgets.calendar.CalendarRenderer
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeRepository
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeWidgetReceiver
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeWidgetReceiver
import com.phoenix.nothingwidget.widgets.utility.GlyphListWidget
import com.phoenix.nothingwidget.widgets.utility.MediaWidget
import com.phoenix.nothingwidget.widgets.weather.WeatherLocationHelper
import com.phoenix.nothingwidget.widgets.weather.WeatherWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NothingLabActivity : ComponentActivity() {
    private val wallpaperController = WallpaperController(this) { message -> toast(message) }
    private val glyphController = GlyphPreviewController(this) { message -> toast(message) }

    // The result does not matter here: without it the update check simply stays silent.
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    private var currentToast: Toast? = null
    private var shortcutTab by mutableIntStateOf(-1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            // Storage: drop update APKs left over from earlier in-app updates (10-20 MB each).
            Thread { UpdateManager.cleanStaleDownloads(applicationContext) }.start()
        }
        UpdateCheckWorker.schedule(applicationContext)
        UpdateCheckWorker.prefs(this).let { prefs ->
            // Ask once; the update notice cannot show without it.
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                !prefs.getBoolean(UpdateCheckWorker.KEY_ASKED_PERMISSION, false)
            ) {
                prefs.edit().putBoolean(UpdateCheckWorker.KEY_ASKED_PERMISSION, true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        glyphController.onCreate()
        wallpaperController.onCreate()
        if (savedInstanceState == null) shortcutTab = tabFromShortcut(intent)

        setContent {
            NothingLabRoot(
                glyph = glyphController,
                wallpaper = wallpaperController,
                shortcutTab = shortcutTab,
                onShortcutHandled = { shortcutTab = -1 },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutTab = tabFromShortcut(intent)
    }

    private fun tabFromShortcut(intent: Intent?): Int = when (intent?.action) {
        ACTION_OPEN_WALLPAPERS -> 1
        ACTION_OPEN_GLYPHS -> 2
        else -> -1
    }

    override fun onStart() {
        super.onStart()
        glyphController.onStart()
        val app = applicationContext
        // Cached once; the Glyph tab then shows finished thumbnails instead of filling them in.
        lifecycleScope.launch(Dispatchers.IO) { GlyphAnimationCatalog.warmPreviews(app) }
        launchWidgetWork(TAG) {
            CalendarRenderer.renderAll(app)
            CalendarAgendaRenderer.renderAll(app)
            GlyphListWidget.refresh(app)
        }
        if (WeatherLocationHelper.hasLocationPermission(this)) {
            // Location fix + network fetch only when the cached weather is stale.
            WeatherWidgetReceiver.refreshIfStale(this)
        }
        if (ScreenTimeRepository.hasUsageAccess(this)) {
            ScreenTimeWidgetReceiver.requestRefresh(this)
            ScreenTimeLargeWidgetReceiver.requestRefresh(this)
        }
    }

    override fun onResume() {
        super.onResume()
        glyphController.onResume()
        wallpaperController.onResume()
        MediaWidget.refresh(applicationContext)
    }

    override fun onStop() {
        glyphController.onStop()
        super.onStop()
    }

    // Reserved for discrete, user-initiated actions (select, preview, errors) - never from the
    // animation refresh ticks, which fire many times a second and would spam toasts.
    private fun toast(message: String) {
        runOnUiThread {
            currentToast?.cancel()
            currentToast = Toast.makeText(this, message, Toast.LENGTH_SHORT).also { it.show() }
        }
    }

    private companion object {
        const val TAG = "NothingLab"
        const val ACTION_OPEN_WALLPAPERS = "dev.personal.glyphlab.action.OPEN_WALLPAPERS"
        const val ACTION_OPEN_GLYPHS = "dev.personal.glyphlab.action.OPEN_GLYPHS"
    }
}
