package com.phoenix.nothingwidget.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoenix.nothingwidget.ui.theme.AppTheme

/**
 * Same look as the widget list row, used for Glyph and Wallpaper lists:
 * thumbnail, bold title with the heart in the top-right corner, one description line,
 * a muted detail line with small outlined pills (Edit, Preview) on the right.
 * Tapping the row is the main action, so there is no Add / Activate / Select button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryRow(
    title: String,
    detail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    description: String = "",
    eyebrow: List<String> = emptyList(),
    highlighted: Boolean = false,
    favorite: Pair<Boolean, () -> Unit>? = null,
    pills: List<Pair<String, () -> Unit>> = emptyList(),
    leading: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .border(1.dp, if (highlighted) colors.primary else colors.cardBorder, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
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
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = favorite.second),
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorite) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
                val chips: @Composable (Modifier) -> Unit = { chipModifier ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = chipModifier) {
                        eyebrow.forEach { label ->
                            Text(
                                text = label,
                                style = AppTheme.typography.chip.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = if (label == "Active") colors.primary else colors.textSecondary,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (label == "Active") colors.primary.copy(alpha = 0.14f) else colors.surfaceVariant,
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                // Chips share the action row when there is no detail text, so the card stays compact.
                val chipsInline = eyebrow.isNotEmpty() && detail.isEmpty() && description.isEmpty()
                if (eyebrow.isNotEmpty() && !chipsInline) {
                    chips(Modifier.padding(top = 3.dp, bottom = 3.dp))
                }
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chipsInline) {
                        chips(Modifier.weight(1f))
                    } else {
                        Text(
                            text = detail,
                            style = AppTheme.typography.subtitle,
                            color = if (highlighted) colors.primary else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    pills.forEach { (label, action) ->
                        // The padded box is the tap target; only the pill outline is drawn.
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = action)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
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
                                    "Stop" -> Icons.Filled.Close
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
                }
            }
        }
    }
}
