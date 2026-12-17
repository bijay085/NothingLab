package dev.personal.glyphlab

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout

/** Keeps a tab composed (scroll and loaded state survive switching) but zero-sized, undrawn and untouchable. */
internal fun Modifier.hiddenWhen(hidden: Boolean): Modifier =
    if (!hidden) this else this.clipToBounds().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(0, 0) { placeable.place(0, 0) }
    }

/** A kept-alive tab with a quick fade-in when selected. */
@androidx.compose.runtime.Composable
internal fun TabHost(visible: Boolean, decoration: Modifier = Modifier, content: @androidx.compose.runtime.Composable () -> Unit) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "tabFade",
    )
    Box(
        Modifier
            .fillMaxSize()
            .hiddenWhen(!visible)
            .graphicsLayer { this.alpha = alpha }
            .then(decoration),
    ) { content() }
}
