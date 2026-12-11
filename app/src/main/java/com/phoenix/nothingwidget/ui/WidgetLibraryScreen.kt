package com.phoenix.nothingwidget.ui

import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.ui.components.CategoryFilter
import com.phoenix.nothingwidget.ui.components.SectionEntry
import com.phoenix.nothingwidget.ui.components.SectionGroupCard
import com.phoenix.nothingwidget.ui.components.ThemeToggleIcon
import com.phoenix.nothingwidget.ui.components.screenArc
import com.phoenix.nothingwidget.ui.components.widgetListItems
import com.phoenix.nothingwidget.ui.model.LibraryFilter
import com.phoenix.nothingwidget.ui.model.WidgetItem
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.AppThemeMode

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WidgetLibraryScreen(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    applyTopInset: Boolean = true,
    catalog: List<WidgetItem>,
    favoriteIds: Set<String>,
    onFavoriteClick: (String) -> Unit,
    onAddToHomeClick: (WidgetItem) -> Unit,
    onCustomizeClick: (WidgetItem) -> Unit,
    installedTypeCount: Int,
    installedInstanceCount: Int,
    recentCount: Int,
    favoriteCount: Int,
    isLoading: Boolean = false,
    onOpenInstalled: () -> Unit,
    onOpenNewlyIntroduced: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSettings: () -> Unit,
    searchQuery: String = "",
    filterLabel: String = "All",
    showFilterSheet: Boolean = false,
    onFilterSheetChange: (Boolean) -> Unit = {},
    onFilterSelected: (String) -> Unit = {},
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val filters = remember(catalog) { LibraryFilter.tabsFor(catalog) }
    val selectedFilter: LibraryFilter = filters.firstOrNull { it.label == filterLabel } ?: LibraryFilter.All
    val query = searchQuery
    val searching = query.isNotBlank()

    val categoryWidgets = remember(selectedFilter, catalog, query) {
        val inCategory = when (val filter = selectedFilter) {
            LibraryFilter.All -> catalog
            LibraryFilter.Games -> catalog.filter { it.isGame }
            is LibraryFilter.Category -> catalog.filter { it.category == filter.category }
        }
        val q = query.trim()
        val filtered = if (q.isEmpty()) {
            inCategory
        } else {
            inCategory.filter { widget ->
                widget.name.contains(q, ignoreCase = true) ||
                    widget.description.contains(q, ignoreCase = true) ||
                    widget.category.label.contains(q, ignoreCase = true) ||
                    widget.metadata.tags.any { it.contains(q, ignoreCase = true) }
            }
        }
        // Glyph Carousel is pinned to the top of the list, right after the My Widgets card.
        filtered.sortedWith(compareBy({ it.id != "glyph_list_widget" }, { it.name.lowercase() }))
    }

    if (showFilterSheet) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { onFilterSheetChange(false) },
            containerColor = colors.surface,
        ) {
            Column(modifier = Modifier.padding(horizontal = dimensions.large).padding(bottom = dimensions.large)) {
                filters.forEach { filter ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onFilterSelected(filter.label)
                                onFilterSheetChange(false)
                            }
                            .padding(vertical = 14.dp),
                    ) {
                        Text(
                            if (filter == LibraryFilter.All && selectedFilter != LibraryFilter.All) "Clear filter" else filter.label,
                            style = AppTheme.typography.cardTitle,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (filter == selectedFilter) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.background, colors.backgroundMuted),
                ),
            )
            .screenArc(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (applyTopInset) Modifier.statusBarsPadding() else Modifier),
        ) {
            if (applyTopInset) {
                LibraryHeader(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onOpenSettings = onOpenSettings,
                )
                Spacer(modifier = Modifier.height(dimensions.headerToTabs))
            }

            Spacer(modifier = Modifier.height(dimensions.small + 4.dp))


            Spacer(modifier = Modifier.height(dimensions.tabsToContent))

            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = dimensions.large,
                    end = dimensions.large,
                    bottom = dimensions.large + dimensions.medium + FloatingBarInset.value,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (searching) {
                    widgetListItems(
                        title = "Results",
                        widgets = categoryWidgets,
                        favoriteIds = favoriteIds,
                        emptyTitle = "No matches",
                        emptyMessage = "No widgets match \"${query.trim()}\".",
                        onFavoriteClick = onFavoriteClick,
                        onAddToHomeClick = onAddToHomeClick,
                        onCustomizeClick = onCustomizeClick,
                        isLoading = isLoading,
                        skeletonCount = 3,
                    )
                } else when (val filter = selectedFilter) {
                    LibraryFilter.All -> {
                        if (!isLoading) item(key = "my-widgets", contentType = "group") {
                            SectionGroupCard(
                                title = "My Widgets",
                                summary = "$installedTypeCount installed · $recentCount new · $favoriteCount favorites",
                                entries = listOf(
                                    SectionEntry(
                                        title = "Installed Widgets",
                                        subtitle = installedSubtitle(installedTypeCount, installedInstanceCount),
                                        muted = installedTypeCount == 0,
                                        onClick = onOpenInstalled,
                                    ),
                                    SectionEntry(
                                        title = "Newly Introduced",
                                        subtitle = countLabel(recentCount, "No new widgets"),
                                        muted = recentCount == 0,
                                        onClick = onOpenNewlyIntroduced,
                                    ),
                                    SectionEntry(
                                        title = "Favorites",
                                        subtitle = countLabel(favoriteCount, "No favorites"),
                                        muted = favoriteCount == 0,
                                        onClick = onOpenFavorites,
                                    ),
                                ),
                            )
                        }

                        widgetListItems(
                            title = null,
                            widgets = categoryWidgets,
                            favoriteIds = favoriteIds,
                            emptyTitle = "No widgets",
                            emptyMessage = "Your widget library is empty.",
                            onFavoriteClick = onFavoriteClick,
                            onAddToHomeClick = onAddToHomeClick,
                            onCustomizeClick = onCustomizeClick,
                            isLoading = isLoading,
                            skeletonCount = catalog.size.coerceIn(2, 4),
                        )
                    }

                    LibraryFilter.Games, is LibraryFilter.Category -> {
                        widgetListItems(
                            title = filter.label,
                            widgets = categoryWidgets,
                            favoriteIds = favoriteIds,
                            emptyTitle = "No widgets",
                            emptyMessage = "No ${filter.label.lowercase()} widgets available.",
                            onFavoriteClick = onFavoriteClick,
                            onAddToHomeClick = onAddToHomeClick,
                            onCustomizeClick = onCustomizeClick,
                            isLoading = isLoading,
                            skeletonCount = 3,
                        )
                    }
                }
            }
        }
    }
}

private fun countLabel(count: Int, emptyLabel: String): String = when (count) {
    0 -> emptyLabel
    1 -> "1 widget"
    else -> "$count widgets"
}

private fun installedSubtitle(types: Int, instances: Int): String {
    if (types == 0) return "Nothing on your home screen"
    return "${countLabel(types, "")} · $instances on home screen"
}

@Composable
private fun LibraryHeader(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val dimensions = AppTheme.dimensions
    val iconSize = 40.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = dimensions.large)
            .padding(top = dimensions.large, bottom = dimensions.small),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_nothing_widget_icon),
                contentDescription = null,
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(dimensions.controlRadius))
                    .background(colors.surface),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Nothing Widget",
                style = typography.title,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            ThemeToggleIcon(
                themeMode = themeMode,
                onToggle = {
                    val next = when (themeMode) {
                        AppThemeMode.NOTHING_PREMIUM -> AppThemeMode.STUDIO_CLEAN
                        AppThemeMode.STUDIO_CLEAN -> AppThemeMode.NOTHING_PREMIUM
                    }
                    onThemeModeChange(next)
                },
            )
        }

        Spacer(modifier = Modifier.height(dimensions.small))

        Text(
            text = "Browse, favorite, and add widgets",
            style = typography.subtitle,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = iconSize + 14.dp),
        )
    }
}
