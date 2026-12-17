package com.phoenix.nothingwidget.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.AppTheme

/** Floating rounded pill snackbar shared by Widget, Glyph and Wallpaper actions. */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val shape = RoundedCornerShape(24.dp)

    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 360.dp),
                shape = shape,
                color = colors.surfaceVariant,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, colors.divider),
                shadowElevation = 10.dp,
            ) {
                val actionLabel = data.visuals.actionLabel
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        start = 18.dp,
                        end = if (actionLabel != null) 8.dp else 18.dp,
                        top = 8.dp,
                        bottom = 8.dp,
                    ),
                ) {
                    Text(
                        text = data.visuals.message,
                        style = typography.subtitle,
                        color = colors.textPrimary,
                    )
                    if (actionLabel != null) {
                        Spacer(Modifier.width(12.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.primary.copy(alpha = 0.14f))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = actionLabel,
                                    onClick = data::performAction,
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = actionLabel,
                                style = typography.button,
                                color = colors.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
