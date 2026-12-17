package com.phoenix.nothingwidget.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.AppTheme
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ThemeToggleIcon(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val iconTint = colors.textPrimary
    val label = if (isDark) "Switch to light theme" else "Switch to dark theme"
    // Animate the two small icon layers on the render thread. Animating layout/content
    // composables here made the icon stutter while the theme was also updating.
    val sunProgress = animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "themeIconProgress",
    )

    IconButton(
        onClick = onToggle,
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = label },
    ) {
        Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            SunIcon(
                tint = iconTint,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        val progress = sunProgress.value
                        alpha = progress
                        scaleX = 0.62f + 0.38f * progress
                        scaleY = 0.62f + 0.38f * progress
                        rotationZ = (1f - progress) * -90f
                    },
            )
            MoonIcon(
                tint = iconTint,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        val progress = 1f - sunProgress.value
                        alpha = progress
                        scaleX = 0.62f + 0.38f * progress
                        scaleY = 0.62f + 0.38f * progress
                        rotationZ = (1f - progress) * 90f
                    },
            )
        }
    }
}

@Composable
private fun SunIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.22f
        drawCircle(color = tint, radius = radius, center = center)

        val rayStart = size.minDimension * 0.34f
        val rayEnd = size.minDimension * 0.48f
        val strokeWidth = size.minDimension * 0.08f
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()
            drawLine(
                color = tint,
                start = Offset(center.x + dx * rayStart, center.y + dy * rayStart),
                end = Offset(center.x + dx * rayEnd, center.y + dy * rayEnd),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun MoonIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(Rect(center = Offset(w * 0.50f, h * 0.50f), radius = w * 0.34f))
            addOval(Rect(center = Offset(w * 0.68f, h * 0.38f), radius = w * 0.28f))
        }
        drawPath(path = path, color = tint)
    }
}
