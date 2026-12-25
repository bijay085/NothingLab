package com.phoenix.nothingwidget.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoenix.nothingwidget.ui.theme.AppTheme

private val ActiveGreen = Color(0xFF22C55E)

/**
 * The one list card used by Widgets, Glyphs and Wallpapers, so all three look identical.
 *
 * A centered thumbnail sits next to the following lines, with an optional [eyebrow] above the title:
 *  1. title (bold) + optional heart
 *  2. one-line description (or [detail] when there is no description)
 *  3. tags on the left, action pills (Edit / Preview / Clear) on the right
 *
 * Tapping the card is the main action; long-press runs [onLongClick].
 */
@OptIn(ExperimentalFoundationApi::class)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = "",
    detail: String = "",
    tags: List<String> = emptyList(),
    highlighted: Boolean = false,
    favorite: Pair<Boolean, () -> Unit>? = null,
    pills: List<Pair<String, () -> Unit>> = emptyList(),
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    eyebrow: String? = null,
    leading: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val longClick = onLongClick
    val shape = RoundedCornerShape(16.dp)
    val subtitle = description.ifEmpty { detail }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 3.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.10f),
            )
            .clip(shape)
            .background(colors.card)
            .border(1.dp, colors.cardBorder, shape)
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                // Always consume long presses: rows without an edit action must stay inert on hold
                // instead of falling through to the normal click/activate action.
                onLongClick = {
                    if (longClick != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        longClick()
                    }
                },
                onLongClickLabel = onLongClickLabel,
            )
            .drawWithContent {
                drawContent()
                // Simple green dot in the top-right corner marks the active item.
                if (highlighted) {
                    drawCircle(ActiveGreen, 4.dp.toPx(), Offset(size.width - 11.dp.toPx(), 11.dp.toPx()))
                }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) { leading() }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(eyebrow, style = AppTheme.typography.tag, color = colors.textSecondary)
            }
            // 1. Title + heart
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = AppTheme.typography.cardTitle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (favorite != null) {
                    val isFavorite = favorite.first
                    val favoriteLabel = if (isFavorite) "Remove from favorites" else "Add to favorites"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = favoriteLabel, onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                favorite.second()
                            }),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = favoriteLabel,
                            tint = if (isFavorite) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            // 2. One-line description
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = AppTheme.typography.subtitle,
                    color = if (highlighted && description.isEmpty()) colors.primary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // 3. Tags left, pills right. Fixed minimum height keeps every card the same size.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp),
            ) {
                // Wraps: in a plain Row a third tag was squeezed into a tall empty sliver.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    val gameColor = gameTagColor()
                    tags.forEach { tag ->
                        WidgetTag(
                            label = tag,
                            tint = if (tag.equals("Game", ignoreCase = true)) gameColor else null,
                            accent = tag.equals("Active", ignoreCase = true),
                        )
                    }
                }
                pills.forEach { (label, action) -> ActionPill(label, action) }
            }
        }
    }
}

/** Soft filled pill; the padded box is the tap target, only the pill is drawn. */
@Composable
private fun ActionPill(label: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = label, onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            })
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.primary.copy(alpha = 0.12f))
                .padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        ) {
            val icon = when (label) {
                "Preview" -> Icons.Filled.PlayArrow
                "Stop", "Clear" -> Icons.Filled.Close
                "Edit" -> Icons.Filled.Edit
                else -> null
            }
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = AppTheme.typography.subtitle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primary,
            )
        }
    }
}
