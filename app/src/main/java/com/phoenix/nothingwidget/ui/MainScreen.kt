package com.phoenix.nothingwidget.ui

import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.Alignment
import com.phoenix.nothingwidget.ui.components.AppSnackbarHost
import com.phoenix.nothingwidget.ui.components.FavoritesScreen
import com.phoenix.nothingwidget.ui.components.InstalledWidgetsScreen
import com.phoenix.nothingwidget.ui.components.NewlyIntroducedScreen
import com.phoenix.nothingwidget.ui.customization.WidgetCustomizationScreen
import com.phoenix.nothingwidget.ui.data.FavoritesStore
import com.phoenix.nothingwidget.ui.data.WidgetCatalog
import com.phoenix.nothingwidget.ui.model.AppDestination
import com.phoenix.nothingwidget.ui.model.WidgetItem
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.widgets.rectangular_clock.CustomizeRectangularClockScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MainScreen(
    searchQuery: String = "",
    filterLabel: String = "All",
    showFilterSheet: Boolean = false,
    onFilterSheetChange: (Boolean) -> Unit = {},
    onFilterSelected: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog = remember(context) { WidgetCatalog.all(context) }
    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Library) }
    val favoritesFlow = remember { FavoritesStore.favoritesFlow(context) }
    val favoriteIds by favoritesFlow.collectAsState(initial = emptySet())
    val requestWeatherLocationPermission = rememberWeatherLocationPermissionRequester()
    val requestScreenTimeUsageAccess = rememberScreenTimeUsageAccessRequester()
    WeatherLocationBootstrap()

    var favoritesReady by remember { mutableStateOf(false) }
    LaunchedEffect(favoritesFlow) {
        favoritesFlow.first()
        favoritesReady = true
    }

    var installedCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var placedWidgetIds by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var installedReady by remember { mutableStateOf(false) }
    LifecycleResumeEffect(catalog) {
        val job = scope.launch {
            val snapshot = withContext(Dispatchers.IO) {
                installedWidgetSnapshot(context.applicationContext, catalog)
            }
            installedCounts = snapshot.counts
            placedWidgetIds = snapshot.firstIds
            installedReady = true
        }
        onPauseOrDispose { job.cancel() }
    }
    val widgetsLoading = !favoritesReady || !installedReady
    val installedWidgets = remember(catalog, installedCounts) {
        catalog.filter { it.id in installedCounts }
    }
    val recentWidgets = remember(catalog) { catalog.filter { it.isRecentlyAdded() } }
    val favoriteWidgets = remember(catalog, favoriteIds) {
        catalog.filter { it.id in favoriteIds }
    }
    val dimensions = AppTheme.dimensions
    val snackbarHostState = remember { SnackbarHostState() }
    val onFavoriteClick: (String) -> Unit = { id ->
        scope.launch {
            val added = FavoritesStore.toggle(context, id)
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = if (added) "Added to favorites" else "Removed from favorites",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                FavoritesStore.setFavorite(context, id, !added)
            }
        }
    }
    val onAddToHomeClick: (WidgetItem) -> Unit = { widget ->
        requestAddWidgetToHome(
            context = context,
            widget = widget,
            requestLocationPermission = requestWeatherLocationPermission,
            requestUsageAccess = requestScreenTimeUsageAccess,
        )
    }
    var customizeReturn by remember { mutableStateOf<AppDestination>(AppDestination.Library) }
    val onCustomizeClick: (WidgetItem) -> Unit = { widget ->
        customizeReturn = destination
        destination = AppDestination.Customize(widget.id)
    }

    BackHandler(
        enabled = destination != AppDestination.Library && destination !is AppDestination.Customize,
    ) {
        destination = AppDestination.Library
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = destination) {
            AppDestination.Library -> {
            WidgetLibraryScreen(
                catalog = catalog,
                favoriteIds = favoriteIds,
                placedWidgetIds = placedWidgetIds,
                onFavoriteClick = onFavoriteClick,
                onAddToHomeClick = onAddToHomeClick,
                onCustomizeClick = onCustomizeClick,
                installedInstanceCount = installedCounts.values.sum(),
                recentCount = recentWidgets.size,
                favoriteCount = favoriteWidgets.size,
                isLoading = widgetsLoading,
                onOpenInstalled = { destination = AppDestination.Installed },
                onOpenNewlyIntroduced = { destination = AppDestination.RecentlyAdded },
                onOpenFavorites = { destination = AppDestination.Favorites },
                searchQuery = searchQuery,
                filterLabel = filterLabel,
                showFilterSheet = showFilterSheet,
                onFilterSheetChange = onFilterSheetChange,
                onFilterSelected = onFilterSelected,
            )
        }

        AppDestination.Installed -> {
            SpecialDestinationHost {
                InstalledWidgetsScreen(
                    widgets = installedWidgets,
                    favoriteIds = favoriteIds,
                    placedWidgetIds = placedWidgetIds,
                    onBack = { destination = AppDestination.Library },
                    onFavoriteClick = onFavoriteClick,
                    onAddToHomeClick = onAddToHomeClick,
                    onCustomizeClick = onCustomizeClick,
                    isLoading = widgetsLoading,
                )
            }
        }

        AppDestination.RecentlyAdded -> {
            SpecialDestinationHost {
                NewlyIntroducedScreen(
                    widgets = recentWidgets,
                    favoriteIds = favoriteIds,
                    placedWidgetIds = placedWidgetIds,
                    onBack = { destination = AppDestination.Library },
                    onFavoriteClick = onFavoriteClick,
                    onAddToHomeClick = onAddToHomeClick,
                    onCustomizeClick = onCustomizeClick,
                    isLoading = widgetsLoading,
                )
            }
        }

        AppDestination.Favorites -> {
            SpecialDestinationHost {
                FavoritesScreen(
                    widgets = favoriteWidgets,
                    favoriteIds = favoriteIds,
                    placedWidgetIds = placedWidgetIds,
                    onBack = { destination = AppDestination.Library },
                    onFavoriteClick = onFavoriteClick,
                    onAddToHomeClick = onAddToHomeClick,
                    onCustomizeClick = onCustomizeClick,
                    isLoading = widgetsLoading,
                )
            }
        }

        is AppDestination.Customize -> {
            val widget = catalog.firstOrNull { it.id == current.widgetId }
            val customization = widget?.customization
            if (widget == null || customization == null) {
                LaunchedEffect(current) { destination = AppDestination.Library }
            } else {
                val close = { destination = customizeReturn }
                SpecialDestinationHost(scrollable = false) {
                    if (current.widgetId == WidgetCatalog.ID_RECTANGULAR_CLOCK) {
                        CustomizeRectangularClockScreen(onBack = close, onAddToHome = { onAddToHomeClick(widget) })
                    } else {
                        WidgetCustomizationScreen(
                            widgetName = widget.name,
                            previewCircular = widget.previewCircular,
                            customization = customization,
                            onBack = close,
                            onAddToHome = { onAddToHomeClick(widget) },
                        )
                    }
                }
            }
        }
        }
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = dimensions.large,
                    end = dimensions.large,
                    bottom = dimensions.large + FloatingBarInset.value,
                ),
        )
    }
}

@Composable
private fun SpecialDestinationHost(
    scrollable: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.background, colors.backgroundMuted),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = dimensions.large)
                .padding(
                    top = dimensions.large,
                    bottom = (if (scrollable) dimensions.large + dimensions.medium else 0.dp) + FloatingBarInset.value,
                ),
        ) {
            content()
        }
    }
}
