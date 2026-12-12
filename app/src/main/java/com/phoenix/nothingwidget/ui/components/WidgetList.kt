package com.phoenix.nothingwidget.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
                onFavoriteClick = { onFavoriteClick(widget.id) },
                onCustomize = { onCustomizeClick(widget) },
                onClick = { onAddToHomeClick(widget) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WidgetRow(
    widget: WidgetItem,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onCustomize: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val context = LocalContext.current
    // Widgets with their own home-screen edit screen: edit the first placed copy (none placed = no button).
    val placedId = remember(widget.id) {
        if (widget.editActivityClassName == null) null
        else AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context.packageName, widget.providerClassName))
            .firstOrNull()
    }
    val onEdit: (() -> Unit)? = when {
        widget.customization != null -> onCustomize
        placedId != null -> {
            {
                context.startActivity(
                    Intent().setClassName(context.packageName, widget.editActivityClassName.orEmpty())
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, placedId)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        else -> null
    }
    Column(modifier = modifier.fillMaxWidth().clip(shape).background(colors.card).border(1.dp, colors.cardBorder, shape)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onEdit)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetPreviewThumbnail(
                previewResId = widget.previewResId,
                contentDescription = "${widget.name} preview",
                size = 56.dp,
                circular = widget.previewCircular,
                onClick = null,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = widget.name,
                        style = AppTheme.typography.cardTitle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (widget.resolvedTags().any { it.equals("Game", ignoreCase = true) }) {
                        WidgetTag(label = "Game", tint = gameTagColor())
                        Spacer(Modifier.width(4.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onFavoriteClick),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    text = widget.description,
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = widget.resolvedTags().filterNot { it.equals("Game", ignoreCase = true) }.take(2).joinToString(" · "),
                        style = AppTheme.typography.subtitle,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (onEdit != null) {
                        // The whole padded box is the tap target (about 44dp tall); only the pill is drawn.
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onEdit)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "Edit",
                                style = AppTheme.typography.subtitle,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(1.dp, colors.primary, RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}