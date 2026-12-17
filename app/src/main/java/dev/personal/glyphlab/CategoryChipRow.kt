package dev.personal.glyphlab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.phoenix.nothingwidget.ui.components.PillChip
import com.phoenix.nothingwidget.ui.theme.AppTheme

/** Category chips for plain string categories. */
@Composable
fun CategoryChipRow(
    categories: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues? = null,
) {
    val dimensions = AppTheme.dimensions

    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dimensions.filterChipSpacing),
        contentPadding = contentPadding ?: PaddingValues(horizontal = dimensions.large),
    ) {
        items(categories, key = { it }) { category ->
            PillChip(
                label = category,
                selected = category == selected,
                onClick = { onSelected(category) },
            )
        }
    }
}
