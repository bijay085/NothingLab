package com.phoenix.nothingwidget.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.AppTheme

/**
 * Quiet ambient background: a fine dot-matrix grid (the Glyph/Nothing signature) that fades
 * out toward the bottom, so content always stays the focus. Sits behind content; never
 * interactive. Drawn as a single point batch, so it stays cheap.
 */
@Composable
fun BackgroundPattern(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val dot = colors.patternPrimary.copy(alpha = if (colors.isDark) 0.10f else 0.12f)
    val fade = colors.background

    Canvas(modifier = modifier.fillMaxSize()) {
        val pitch = 18.dp.toPx()
        val points = ArrayList<Offset>()
        var y = pitch / 2f
        while (y < size.height) {
            var x = pitch / 2f
            while (x < size.width) {
                points += Offset(x, y)
                x += pitch
            }
            y += pitch
        }
        drawPoints(
            points = points,
            pointMode = PointMode.Points,
            color = dot,
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Fade the grid out toward the bottom so lower content sits on a clean surface.
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.35f to Color.Transparent,
                1f to fade,
            ),
        )
    }
}
