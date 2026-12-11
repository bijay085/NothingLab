package dev.personal.glyphlab

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.AppTheme

/**
 * Same visual language as the Widgets tab's category chips (CategoryFilter), just generalized
 * to plain string categories instead of the widget-specific LibraryFilter type.
 */
@Composable
fun CategoryChipRow(
    categories: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues? = null,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val dimensions = AppTheme.dimensions

    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dimensions.filterChipSpacing),
        contentPadding = contentPadding ?: PaddingValues(horizontal = dimensions.large),
    ) {
        items(categories, key = { it }) { category ->
            val isSelected = category == selected
            val shape = RoundedCornerShape(dimensions.chipRadius)
            val background by animateColorAsState(
                targetValue = if (isSelected) colors.primary else colors.chipUnselected,
                label = "categoryChipBackground",
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimary else colors.chipUnselectedText,
                label = "categoryChipContent",
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(dimensions.filterChipHeight)
                    .clip(shape)
                    .background(background)
                    .border(dimensions.hairline, if (isSelected) colors.primary else colors.divider, shape)
                    .clickable { onSelected(category) }
                    .padding(horizontal = 14.dp),
            ) {
                Text(text = category, style = typography.chip, color = contentColor)
            }
        }
    }
}
