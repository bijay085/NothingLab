package dev.personal.glyphlab
import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import android.app.TimePickerDialog
import android.widget.Toast
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.phoenix.nothingwidget.ui.components.LibraryRow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoenix.nothingwidget.ui.FilterSheetRow
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppTheme

internal val MatrixTile = androidx.compose.ui.graphics.Color(0xFF0A0A0A)
internal val MatrixTileBorder = androidx.compose.ui.graphics.Color(0xFF1C1C1C)
internal val LedOn = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
internal val LedOff = androidx.compose.ui.graphics.Color(0x14FFFFFF)

/**
 * Hardware-faithful preview: a dark tile (in both themes, like the phone's back) showing only
 * the 137 real LED positions. Lit LEDs get a soft glow; unlit ones are faint dots.
 */
@Composable
internal fun GlyphPatternPreview(
    pattern: PixelPattern,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.controlRadius)
    Canvas(
        modifier = modifier
            .clip(shape)
            .background(MatrixTile)
            .border(1.dp, MatrixTileBorder, shape),
    ) {
        val side = size.minDimension * 0.86f
        if (side <= 0f) return@Canvas
        val pitch = side / PixelPattern.SIDE
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val radius = pitch * 0.32f
        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                if (!PixelPattern.isLed(x, y)) continue
                val center = androidx.compose.ui.geometry.Offset(
                    left + (x + 0.5f) * pitch,
                    top + (y + 0.5f) * pitch,
                )
                if (pattern[x, y]) {
                    drawCircle(LedOn.copy(alpha = 0.18f), radius * 1.9f, center)
                    drawCircle(LedOn, radius, center)
                } else {
                    drawCircle(LedOff, radius, center)
                }
            }
        }
    }
}

/** Flat list row: thumbnail, name + plain metadata, then Preview and Activate side by side. */
@Composable
internal fun GlyphCatalogCard(
    title: String,
    pattern: PixelPattern,
    description: String = "",
    tags: List<String>,
    selected: Boolean,
    secondaryAction: Pair<String, () -> Unit>?,
    primaryAction: Pair<String, () -> Unit>,
    primaryEnabled: Boolean = true,
    extraAction: Pair<String, () -> Unit>? = null,
    favoriteAction: Pair<Boolean, () -> Unit>? = null,
    activeDot: Boolean = false,
    thumbnailLoading: Boolean = false,
    eyebrow: String? = null,
) {
    LibraryRow(
        title = title,
        description = description,
        eyebrow = eyebrow,
        tags = tags,
        onClick = if (primaryEnabled) primaryAction.second else ({}),
        highlighted = activeDot || selected,
        onLongClick = extraAction?.second,
        onLongClickLabel = extraAction?.let { "Edit Glyph" },
        favorite = favoriteAction,
        pills = listOfNotNull(
            extraAction?.let { "Edit" to it.second },
            secondaryAction,
        ),
    ) {
        if (thumbnailLoading) {
            com.phoenix.nothingwidget.ui.components.SkeletonBox(Modifier.size(56.dp), RoundedCornerShape(10.dp))
        } else {
            GlyphPatternPreview(pattern = pattern, modifier = Modifier.size(56.dp))
        }
    }
}

/** 32dp visual button inside a compact 40dp touch target. */
@Composable
internal fun CompactButton(
    text: String,
    onClick: () -> Unit,
    filled: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = AppTheme.colors
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val shape = RoundedCornerShape(10.dp)
    val container = when {
        !filled -> androidx.compose.ui.graphics.Color.Transparent
        enabled -> colors.primary
        else -> colors.surfaceVariant
    }
    val content = when {
        !filled -> colors.textPrimary
        enabled -> colors.onPrimary
        else -> colors.textPrimary
    }
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            }),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(shape)
                .background(container)
                .then(if (filled) Modifier else Modifier.border(1.dp, colors.divider, shape)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text,
                style = AppTheme.typography.button,
                color = content,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SheetRow(
    title: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val textColor = if (destructive) colors.alert else colors.textPrimary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(width = 1.dp, color = colors.cardBorder, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(title, style = AppTheme.typography.cardTitle, color = textColor)
    }
}
/** Lets the user choose exactly one of a slot's animations (buttons 1, 2, 3...); nothing for a single one. */
@Composable
internal fun GlyphVariantPicker(id: String, store: PatternStore, phone3: Boolean, onChanged: () -> Unit) {
    val variants = GlyphAnimationCatalog.variants(id, phone3)
    if (variants.size < 2) return
    var selected by remember(id) { mutableStateOf(GlyphAnimationCatalog.selectedVariantKey(store, id, phone3)) }
    Text("Animation", style = AppTheme.typography.cardTitle, color = AppTheme.colors.textPrimary)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        variants.forEachIndexed { index, variant ->
            SecondaryActionButton(
                text = (index + 1).toString(),
                onClick = {
                    selected = variant.key
                    store.setVariantKey(id, variant.key)
                    GlyphAnimationCatalog.invalidatePreview(id)
                    onChanged()
                },
                modifier = Modifier.weight(1f),
                accent = selected == variant.key,
            )
        }
    }
}

/** Keeps one cached battery broadcast while [enabled]; avoids a receiver IPC in every list row. */
@Composable
internal fun rememberBatteryState(enabled: Boolean): androidx.compose.runtime.State<Intent?> {
    val context = LocalContext.current
    val state = remember { mutableStateOf<Intent?>(null) }
    DisposableEffect(enabled) {
        if (!enabled) {
            state.value = null
            return@DisposableEffect onDispose { }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                state.value = intent
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        state.value = context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return state
}

/** Seven M-T-W-T-F-S-S toggles for a bitmask (Monday = bit 0); at least one day stays on. */
@Composable
internal fun TriggerDaysRow(mask: Int, onChange: (Int) -> Unit) {
    val colors = AppTheme.colors
    val dayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { day, label ->
            val on = mask and (1 shl day) != 0
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) colors.primary else colors.surfaceVariant)
                    .semantics {
                        this.contentDescription = dayNames[day]
                        this.selected = on
                    }
                    .clickable(role = Role.Checkbox) {
                        val next = mask xor (1 shl day)
                        if (next != 0) onChange(next)
                    },
            ) {
                Text(
                    label,
                    style = AppTheme.typography.chip,
                    color = if (on) colors.onPrimary else colors.textSecondary,
                )
            }
        }
    }
}
