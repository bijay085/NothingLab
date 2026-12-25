package dev.personal.glyphlab

import android.Manifest
import android.app.NotificationManager
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.database.ContentObserver
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.nothing.ketchum.GlyphMatrixManager
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.ui.MainScreen
import com.phoenix.nothingwidget.ui.components.screenArc
import com.phoenix.nothingwidget.widgets.utility.GlyphListWidget
import com.phoenix.nothingwidget.widgets.utility.GlyphStatusWidget
import com.phoenix.nothingwidget.widgets.utility.MediaWidget
import com.phoenix.nothingwidget.ui.data.ThemePreferences
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import com.phoenix.nothingwidget.ui.theme.NothingWidgetTheme
import com.phoenix.nothingwidget.widgets.calendar.CalendarAgendaRenderer
import com.phoenix.nothingwidget.widgets.calendar.CalendarRenderer
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeRepository
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeWidgetReceiver
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeWidgetReceiver
import com.phoenix.nothingwidget.widgets.weather.WeatherLocationHelper
import com.phoenix.nothingwidget.widgets.weather.WeatherWidgetReceiver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.Composable

@Composable
internal fun NothingLabRoot(
    glyph: GlyphPreviewController,
    wallpaper: WallpaperController,
    shortcutTab: Int = -1,
    onShortcutHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val initialThemeMode = remember { ThemePreferences.initialThemeMode(context) }
    var themeMode by remember { mutableStateOf(initialThemeMode) }
    var pendingThemeMode by remember { mutableStateOf<AppThemeMode?>(null) }
    LaunchedEffect(Unit) {
        ThemePreferences.themeModeFlow(context).collect { stored ->
            val pending = pendingThemeMode
            if (pending == null) {
                themeMode = stored
            } else if (stored == pending) {
                pendingThemeMode = null
            }
        }
    }
    val updateProgress by UpdateManager.progress.collectAsState()
    val availableUpdate by UpdateManager.availableUpdate.collectAsState()
    val isCheckingForUpdate by UpdateManager.checking.collectAsState()
    val updateCheckStatus by UpdateManager.checkStatus.collectAsState()
    val onThemeModeChange: (AppThemeMode) -> Unit = { mode ->
        if (themeMode != mode) {
            // Apply the new palette immediately; persisting to DataStore must not delay the frame.
            themeMode = mode
            pendingThemeMode = mode
            scope.launch { ThemePreferences.setThemeMode(context, mode) }
        }
    }
    var selectedTab by rememberSaveable {
        mutableIntStateOf(if (shortcutTab == 1 || shortcutTab == 2) shortcutTab else 0)
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var glyphImportSheet by rememberSaveable { mutableStateOf(false) }
    var wallpaperInfoOpen by rememberSaveable { mutableStateOf(false) }
    val visitedTabs = remember { mutableStateListOf<Int>() }
    var widgetFilter by rememberSaveable { mutableStateOf("All") }
    var widgetFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(shortcutTab) {
        if (shortcutTab == 1 || shortcutTab == 2) {
            showSettings = false
            wallpaper.wallpaperPreviewMode = false
            selectedTab = shortcutTab
            searchQuery = ""
            onShortcutHandled()
        }
    }

    // Scrolling a list closes the keyboard so the results aren't stuck behind it.
    val focusManager = LocalFocusManager.current
    val hideKeyboardOnScroll = remember(focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y != 0f) focusManager.clearFocus()
                return Offset.Zero
            }
        }
    }

    NothingWidgetTheme(themeMode = themeMode) {
        if (showSettings) {
            GlobalSettingsScreen(
                onDismiss = { showSettings = false },
                glyphEnabled = glyph.glyphEnabled,
                alwaysOnActive = glyph.alwaysOnActive,
                notificationAccessEnabled = glyph.notificationAccessEnabled,
                wallpaperKeepRunningWhenLocked = wallpaper.wallpaperKeepRunningWhenLocked,
                wallpaperSoundEnabled = wallpaper.wallpaperSoundEnabled,
                wallpaperSoundWhileLocked = wallpaper.wallpaperSoundWhileLocked,
                onWallpaperKeepRunningChanged = wallpaper::updateWallpaperKeepRunningWhenLocked,
                onWallpaperSoundChanged = wallpaper::updateWallpaperSoundEnabled,
                onWallpaperSoundWhileLockedChanged = wallpaper::updateWallpaperSoundWhileLocked,
                availableUpdateVersion = availableUpdate?.version,
                availableUpdateNotes = availableUpdate?.notes,
                isCheckingForUpdate = isCheckingForUpdate,
                updateCheckStatus = updateCheckStatus,
                onCheckForUpdates = { force -> UpdateManager.check(appContext, force) },
                onInstallUpdate = { UpdateManager.install(appContext) },
                updateProgress = updateProgress,
                onCancelUpdate = { UpdateManager.cancel() },
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onOpenGlyphSettings = glyph::openGlyphSettings,
                onOpenToySettings = glyph::openToySettings,
                onOpenNotificationSettings = glyph::openNotificationSettings,
            )
        } else {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            if (!wallpaper.wallpaperPreviewMode) {
                MainTabBar(
                selectedTab = selectedTab,
                onThemeModeChange = onThemeModeChange,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onOpenSettings = { showSettings = true },
                onImportClick = if (selectedTab == 2) ({ glyphImportSheet = true }) else null,
                onFilterClick = if (selectedTab == 0) ({ widgetFilterSheet = true }) else null,
                filterActive = widgetFilter != "All",
                onInfoClick = if (selectedTab == 1) ({ wallpaperInfoOpen = true }) else null,
            )
            }
            Box(modifier = Modifier.weight(1f).nestedScroll(hideKeyboardOnScroll)) {
                SideEffect { if (selectedTab !in visitedTabs) visitedTabs.add(selectedTab) }
                // Warm the other tabs shortly after launch so the first switch is already smooth.
                LaunchedEffect(Unit) {
                    for (tab in listOf(2, 1, 0)) {
                        kotlinx.coroutines.delay(400)
                        if (tab !in visitedTabs) visitedTabs.add(tab)
                    }
                }
                if (2 in visitedTabs || selectedTab == 2) TabHost(visible = selectedTab == 2, decoration = Modifier.screenArc(2)) {
                    GlyphLibraryScreen(
                        notificationAccessEnabled = glyph.notificationAccessEnabled,
                        selectedId = glyph.selectedId,
                        pattern = glyph.selectedPattern(),
                        connected = glyph.connected,
                        glyphEnabled = glyph.glyphEnabled,
                        alwaysOnActive = glyph.alwaysOnActive,
                        statusText = glyph.statusText,
                        onPatternSelected = glyph::selectPattern,
                        onPreviewDesign = glyph::previewDesign,
                        onClearGlyph = glyph::clearGlyph,
                        onShowPattern = { glyph.previewDesign(glyph.selectedId) },
                        onOpenGlyphSettings = glyph::openGlyphSettings,
                        onOpenToySettings = glyph::openToySettings,
                        onOpenNotificationSettings = glyph::openNotificationSettings,
                        onStopPreview = { glyph.stopLive() },
                        onImportJson = glyph::openGlyphJsonPicker,
                        showImportSheet = glyphImportSheet,
                        onImportSheetChange = { glyphImportSheet = it },
                        onImportJsonText = { json -> glyph.importCustomAnimation { json } },
                        personalAnimationRevision = glyph.customAnimationRevision,
                        onUsePersonalAnimation = glyph::usePersonalAnimation,
                        onRemovePersonalAnimation = glyph::removePersonalAnimation,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        notificationEnabled = glyph::notificationEnabled,
                        onNotificationEnabledChanged = glyph::updateNotificationEnabled,
                        onNotificationEnabledAllChanged = glyph::updateAllNotificationsEnabled,
                    )
                }
                if (1 in visitedTabs || selectedTab == 1) TabHost(visible = selectedTab == 1, decoration = Modifier.screenArc(1)) {
                    VideoWallpaperScreen(
                        showInfo = wallpaperInfoOpen,
                        onInfoDismiss = { wallpaperInfoOpen = false },
                        fitMode = wallpaper.wallpaperFitMode,
                        onFitModeChange = wallpaper::updateWallpaperFitMode,
                        hasVideo = wallpaper.hasWallpaperVideo,
                        wallpaperApplied = wallpaper.wallpaperApplied,
                        activeWallpaperLabel = wallpaper.wallpaperMimeType?.let(wallpaper::wallpaperTypeLabel),
                        selectedAssetUri = wallpaper.wallpaperAssetUri,
                        wallpaperAssetRevision = wallpaper.wallpaperAssetRevision,
                        wallpaperMimeType = wallpaper.wallpaperMimeType,
                        statusText = wallpaper.wallpaperStatusText,
                        requirementText = remember { VideoWallpaperAnalyzer.requirement(appContext) },
                        hasMediaPermission = wallpaper.hasMediaPermission,
                        deviceVideos = wallpaper.deviceVideoOptions,
                        onRequestMediaPermission = wallpaper::requestMediaPermission,
                        onRequestImagePermission = wallpaper::requestImagePermission,
                        onSelectDeviceVideo = wallpaper::selectDeviceVideo,
                        onPreviewDeviceVideo = wallpaper::previewDeviceVideo,
                        onSelectDeviceImage = wallpaper::selectDeviceImage,
                        onPreviewDeviceImage = wallpaper::previewDeviceImage,
                        hasImagePermission = wallpaper.hasImagePermission,
                        deviceImages = wallpaper.deviceImageOptions,
                        deviceGifs = wallpaper.deviceGifOptions,
                        onChooseWallpaper = wallpaper::chooseWallpaper,
                        onApplyWallpaper = { mode ->
                            wallpaper.updateWallpaperFitMode(mode)
                            wallpaper.applyWallpaperVideo()
                        },
                        onClearWallpaper = wallpaper::clearWallpaper,
                        onPreviewModeChanged = { wallpaper.wallpaperPreviewMode = it },
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                    )
                }
                if (0 in visitedTabs || selectedTab == 0) TabHost(visible = selectedTab == 0) {
                    MainScreen(
                        searchQuery = searchQuery,
                        filterLabel = widgetFilter,
                        showFilterSheet = widgetFilterSheet,
                        onFilterSheetChange = { widgetFilterSheet = it },
                        onFilterSelected = { widgetFilter = it },
                    )
                }
            // Hidden while the keyboard is open so it doesn't ride above it.
            val density = LocalDensity.current
            val barVisible = !wallpaper.wallpaperPreviewMode && WindowInsets.ime.getBottom(density) == 0
            val navInset = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
            SideEffect {
                // Scrolling screens pad their bottom by this so nothing hides behind the floating bar.
                FloatingBarInset.value = if (barVisible) 80.dp + navInset else 0.dp
            }
            if (barVisible) {
                MainBottomBar(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    selectedTab = selectedTab,
                    onTabSelected = {
                        wallpaper.wallpaperPreviewMode = false
                        selectedTab = it
                        searchQuery = ""
                    },
                )
            }
                }
        }
        }
    }
}
