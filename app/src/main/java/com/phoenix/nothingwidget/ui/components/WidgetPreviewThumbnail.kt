package com.phoenix.nothingwidget.ui.components

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

/**
 * Single-layer widget preview.
 *
 * Correct: [Preview container] → [Widget image]
 * Wrong: nested card / surface / image box / widget stack.
 */
@Composable
fun WidgetPreviewThumbnail(
    @DrawableRes previewResId: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    circular: Boolean = false,
) {
    val displaySize = size + 16.dp
    val shape: Shape = if (circular) {
        CircleShape
    } else {
        RoundedCornerShape(20.dp)
    }

    val context = LocalContext.current
    val drawable = remember(previewResId) {
        loadPreviewDrawable(context, previewResId)
    }
    val painter = remember(drawable) { ResourceDrawablePainter(drawable) }

    Image(
        painter = painter,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(displaySize)
            .shadow(
                elevation = 4.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.22f),
            )
            .clip(shape)
            .clickable(onClick = onClick),
    )
}

private fun loadPreviewDrawable(context: Context, @DrawableRes resourceId: Int): Drawable =
    requireNotNull(context.getDrawable(resourceId)) {
        "Preview drawable $resourceId could not be loaded"
    }

private class ResourceDrawablePainter(
    private val drawable: Drawable,
) : Painter() {
    override val intrinsicSize: Size = if (
        (drawable.intrinsicWidth > 0) && (drawable.intrinsicHeight > 0)
    ) {
        Size(drawable.intrinsicWidth.toFloat(), drawable.intrinsicHeight.toFloat())
    } else {
        Size.Unspecified
    }

    override fun DrawScope.onDraw() {
        drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        drawIntoCanvas { canvas -> drawable.draw(canvas.nativeCanvas) }
    }
}
