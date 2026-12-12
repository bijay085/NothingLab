package com.phoenix.nothingwidget.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.AppTheme

/**
 * Subtle "machined" top edge for app cards: a faint highlight along the top border that fades
 * out before the rounded corners. Dark theme only (on paper it would read as dirt).
 * Apply after `.background(...)` so it sits above the fill and below content.
 */
@Composable
fun Modifier.cardDecoration(): Modifier {
    val colors = AppTheme.colors
    if (!colors.isDark) return this
    val highlight = colors.textPrimary.copy(alpha = 0.07f)

    return this.drawBehind {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.25f to highlight,
                0.75f to highlight,
                1f to Color.Transparent,
            ),
            size = Size(size.width, 1.dp.toPx()),
        )
    }
}

/**
 * One clean, soft shadow for every raised surface: a short, low-opacity lift on paper. In dark
 * mode a shadow is invisible on near-black, so surfaces rely on their hairline border instead.
 * Apply before `.clip(...)`.
 */
@Composable
fun Modifier.softShadow(shape: Shape): Modifier {
    val colors = AppTheme.colors
    if (colors.isDark) return this
    return this.shadow(
        elevation = 6.dp,
        shape = shape,
        ambientColor = colors.shadow.copy(alpha = 0.05f),
        spotColor = colors.shadow.copy(alpha = 0.12f),
    )
}

/**
 * Quiet background structure for a whole screen, drawn behind everything. Each [variant] is a
 * different composition (0 Widgets, 1 Wallpaper, 2 Glyph) so the tabs do not look copied:
 * soft discs, thin rings and a small dot-matrix patch, all in the primary color at low alpha.
 * Apply right after the screen's `.background(...)`.
 */
@Composable
fun Modifier.screenArc(variant: Int = 0): Modifier {
    val colors = AppTheme.colors
    val fill = colors.primary.copy(alpha = 0.07f)
    val soft = colors.primary.copy(alpha = 0.045f)
    val ring = colors.primary.copy(alpha = if (colors.isDark) 0.12f else 0.14f)
    val dot = colors.primary.copy(alpha = if (colors.isDark) 0.22f else 0.20f)
    return this.drawBehind {
        val w = size.width
        val h = size.height
        val hairline = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
        fun disc(cx: Float, cy: Float, r: Float, color: androidx.compose.ui.graphics.Color) =
            drawCircle(color, r, androidx.compose.ui.geometry.Offset(cx, cy))
        fun ring(cx: Float, cy: Float, r: Float) =
            drawCircle(ring, r, androidx.compose.ui.geometry.Offset(cx, cy), style = hairline)
        fun dots(x: Float, y: Float, cols: Int, rows: Int) {
            val pitch = 12.dp.toPx()
            for (c in 0 until cols) for (r in 0 until rows) {
                drawCircle(dot, 1.4.dp.toPx(), androidx.compose.ui.geometry.Offset(x + c * pitch, y + r * pitch))
            }
        }
        when (variant) {
            0 -> {
                disc(w * 1.05f, h * 0.34f, w * 0.9f, fill)
                ring(w * 1.05f, h * 0.34f, w * 1.1f)
                disc(-w * 0.1f, h * 0.9f, w * 0.55f, soft)
                ring(-w * 0.1f, h * 0.9f, w * 0.75f)
                dots(w * 0.08f, h * 0.45f, 4, 4)
            }
            1 -> {
                disc(-w * 0.05f, h * 0.2f, w * 0.7f, fill)
                ring(-w * 0.05f, h * 0.2f, w * 0.92f)
                disc(w * 1.0f, h * 0.88f, w * 0.8f, soft)
                ring(w * 1.0f, h * 0.88f, w * 1.0f)
                dots(w * 0.78f, h * 0.38f, 5, 3)
            }
            else -> {
                val c = androidx.compose.ui.geometry.Offset(w * 0.98f, h * 0.55f)
                disc(c.x, c.y, w * 0.45f, fill)
                ring(c.x, c.y, w * 0.65f)
                ring(c.x, c.y, w * 0.85f)
                ring(c.x, c.y, w * 1.05f)
                disc(w * 0.05f, h * 0.12f, w * 0.35f, soft)
                dots(w * 0.1f, h * 0.7f, 5, 5)
            }
        }
    }
}
/** Raised surface for a screen's primary controls or current selection. */
@Composable
fun Modifier.featureSurface(shape: Shape = RoundedCornerShape(22.dp)): Modifier {
    val colors = AppTheme.colors
    val highlight = lerp(colors.card, colors.primary, if (colors.isDark) 0.24f else 0.13f)
    return softShadow(shape)
        .clip(shape)
        .background(Brush.linearGradient(listOf(highlight, colors.card, colors.backgroundMuted)))
        .cardDecoration()
        .border(1.dp, colors.previewBorder, shape)
}
