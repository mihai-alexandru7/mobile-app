package com.florilegia.ui.screens.store.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.florilegia.ui.components.OvalBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookGenresCard(genreNames: List<String>) {
    if (genreNames.isEmpty()) return

    BookDetailSectionCard(
        title = "Genres",
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            genreNames.forEach { genre ->
                OvalBadge(
                    text = genre,
                    textStyle = MaterialTheme.typography.labelLarge,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
    }
}