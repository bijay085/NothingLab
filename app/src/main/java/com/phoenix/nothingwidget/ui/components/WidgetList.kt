package com.phoenix.nothingwidget.ui.components

import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoenix.nothingwidget.ui.model.WidgetItem
import com.phoenix.nothingwidget.ui.theme.AppTheme

/**
 * One widget per row: preview, name, one-line description, size/type, heart and Add.
 */
@Composable
fun WidgetList(
    title: String,
    widgets: List<WidgetItem>,
    favoriteIds: Set<String>,
    placedWidgetIds: Map<String, Int> = emptyMap(),
    emptyTitle: String,
    emptyMessage: String,
    onFavoriteClick: (String) -> Unit,
    onAddToHomeClick: (WidgetItem) -> Unit,
    onCustomizeClick: (WidgetItem) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    skeletonCount: Int = 3,
) {
    if (isLoading) {
        WidgetListSkeleton(
            title = title,
            count = skeletonCount,
            modifier = modifier,
        )
        return
    }

    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val dimensions = AppTheme.dimensions

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = typography.section.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )

        if (widgets.isEmpty()) {
            EmptyState(
                title = emptyTitle,
                message = emptyMessage,
            )
        } else {
            widgets.forEach { widget ->
                WidgetRow(
                    widget = widget,
                    isFavorite = widget.id in favoriteIds,
                    placedWidgetId = placedWidgetIds[widget.id],
                    onFavoriteClick = { onFavoriteClick(widget.id) },
                    onCustomize = { onCustomizeClick(widget) },
                    onClick = { onAddToHomeClick(widget) },
                )
            }
        }
    }
}

/**
 * Lazy version of [WidgetList] for screens that already scroll: only visible rows are composed,
 * and rows animate when the list is filtered or a favorite changes.
 */
fun LazyListScope.widgetListItems(
    title: String?,
    widgets: List<WidgetItem>,
    favoriteIds: Set<String>,
    placedWidgetIds: Map<String, Int> = emptyMap(),
    emptyTitle: String,
    emptyMessage: String,
    onFavoriteClick: (String) -> Unit,
    onAddToHomeClick: (WidgetItem) -> Unit,
    onCustomizeClick: (WidgetItem) -> Unit,
    isLoading: Boolean = false,
    skeletonCount: Int = 3,
) {
    if (title != null) item(key = "title:$title", contentType = "title") {
        Text(
            text = title,
            style = AppTheme.typography.section.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
            color = AppTheme.colors.textPrimary,
            modifier = Modifier.animateItem(),
        )
    }
    when {
        isLoading -> items(skeletonCount, key = { "skeleton:$it" }, contentType = { "skeleton" }) {
            WidgetRowSkeleton()
        }
        widgets.isEmpty() -> item(key = "empty", contentType = "empty") {
            EmptyState(title = emptyTitle, message = emptyMessage)
        }
        else -> items(widgets, key = { it.id }, contentType = { "widget" }) { widget ->
            WidgetRow(
                widget = widget,
                isFavorite = widget.id in favoriteIds,
                placedWidgetId = placedWidgetIds[widget.id],
                onFavoriteClick = { onFavoriteClick(widget.id) },
                onCustomize = { onCustomizeClick(widget) },
                onClick = { onAddToHomeClick(widget) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}
@Composable
private fun WidgetRow(
    widget: WidgetItem,
    isFavorite: Boolean,
    placedWidgetId: Int?,
    onFavoriteClick: () -> Unit,
    onCustomize: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Widgets with a dedicated editor use the first placed instance.
    val editActivity = widget.editActivityClassName
    val editId = placedWidgetId
    val isCarousel = widget.id == "glyph_list_widget"
    val onEdit: (() -> Unit)? = when {
        widget.customization != null -> onCustomize
        editActivity != null && (editId != null || isCarousel) -> {
            {
                context.startActivity(
                    Intent().setClassName(context.packageName, editActivity)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, editId ?: AppWidgetManager.INVALID_APPWIDGET_ID)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        else -> null
    }
    LibraryRow(
        title = widget.name,
        description = widget.description,
        tags = widget.resolvedTags().sortedByDescending { it.equals("Game", ignoreCase = true) }.take(2),
        onClick = onClick,
        onLongClick = onEdit,
        onLongClickLabel = if (onEdit != null) "Edit widget" else null,
        modifier = modifier,
        favorite = isFavorite to onFavoriteClick,
        pills = listOfNotNull(onEdit?.let { "Edit" to it }),
    ) {
        WidgetPreviewThumbnail(
            previewResId = widget.previewResId,
            contentDescription = "${widget.name} preview",
            size = 56.dp,
            circular = widget.previewCircular,
            onClick = null,
        )
    }
}
