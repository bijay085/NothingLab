package com.phoenix.nothingwidget.ui

import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoenix.nothingwidget.ui.components.widgetListItems
import com.phoenix.nothingwidget.ui.model.LibraryFilter
import com.phoenix.nothingwidget.ui.model.WidgetItem
import com.phoenix.nothingwidget.ui.theme.AppTheme

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WidgetLibraryScreen(
    catalog: List<WidgetItem>,
    favoriteIds: Set<String>,
    placedWidgetIds: Map<String, Int> = emptyMap(),
    onFavoriteClick: (String) -> Unit,
    onAddToHomeClick: (WidgetItem) -> Unit,
    onCustomizeClick: (WidgetItem) -> Unit,
    installedInstanceCount: Int,
    recentCount: Int,
    favoriteCount: Int,
    isLoading: Boolean = false,
    onOpenInstalled: () -> Unit,
    onOpenNewlyIntroduced: () -> Unit,
    onOpenFavorites: () -> Unit,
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
                    val clearsFilter = filter == LibraryFilter.All && selectedFilter != LibraryFilter.All
                    FilterSheetRow(
                        label = if (clearsFilter) "Clear filter" else filter.label,
                        selected = filter == selectedFilter,
                        clearsFilter = clearsFilter,
                    ) {
                        onFilterSelected(filter.label)
                        onFilterSheetChange(false)
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = dimensions.large,
                    end = dimensions.large,
                    top = dimensions.medium,
                    bottom = dimensions.large + dimensions.medium + FloatingBarInset.value,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (searching) {
                    widgetListItems(
                        title = "Results",
                        widgets = categoryWidgets,
                        favoriteIds = favoriteIds,
                        placedWidgetIds = placedWidgetIds,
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = dimensions.large)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    LibraryShortcut("Installed", installedInstanceCount, onOpenInstalled, Modifier.weight(1f))
                                    LibraryShortcut("New", recentCount, onOpenNewlyIntroduced, Modifier.weight(1f))
                                    LibraryShortcut("Favorites", favoriteCount, onOpenFavorites, Modifier.weight(1f))
                                }
                            }
                        }

                        widgetListItems(
                            title = "All widgets",
                            widgets = categoryWidgets,
                            favoriteIds = favoriteIds,
                            placedWidgetIds = placedWidgetIds,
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
                            placedWidgetIds = placedWidgetIds,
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

@Composable
internal fun FilterSheetRow(
    label: String,
    selected: Boolean,
    clearsFilter: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
    ) {
        Text(
            label,
            style = AppTheme.typography.cardTitle,
            color = if (clearsFilter) colors.alert else colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = colors.textPrimary)
        }
    }
}

@Composable
private fun LibraryShortcut(label: String, count: Int, onClick: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    TextButton(onClick = onClick, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                count.toString(),
                style = AppTheme.typography.title.copy(fontSize = 27.sp, lineHeight = 32.sp),
                color = colors.textPrimary,
            )
            Text(label, style = AppTheme.typography.category, color = colors.textSecondary)
        }
    }
}
