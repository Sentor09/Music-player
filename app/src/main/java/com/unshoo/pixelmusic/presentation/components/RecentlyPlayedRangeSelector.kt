package com.unshoo.pixelmusic.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.unshoo.pixelmusic.data.stats.StatsTimeRange
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing

@Composable
fun RecentlyPlayedRangeSelector(
    selected: StatsTimeRange,
    onRangeSelected: (StatsTimeRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = EditorialSpacing.screen),
    ) {
        items(StatsTimeRange.entries, key = { it.name }) { range ->
            val active = selected == range
            Surface(
                selected = active,
                onClick = { onRangeSelected(range) },
                modifier = Modifier.semantics { role = Role.Tab },
                shape = CircleShape,
                color = if (active) Color.White else CollectionDetailControlSurface,
                contentColor = if (active) CollectionDetailSurface else Color.White,
            ) {
                Text(
                    range.displayName,
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}
