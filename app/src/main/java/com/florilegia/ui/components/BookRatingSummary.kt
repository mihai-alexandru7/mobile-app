package com.florilegia.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun BookRatingSummary(
    averageRating: Double,
    ratingCount: Long,
    modifier: Modifier = Modifier,
    emptyText: String? = null,
    verbose: Boolean = false,
) {
    if (ratingCount <= 0L && emptyText == null) return

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
        )
        val text = when {
            ratingCount <= 0L -> emptyText.orEmpty()
            verbose -> "${String.format(Locale.US, "%.1f", averageRating)} ($ratingCount review${if (ratingCount == 1L) "" else "s"})"
            else -> "${String.format(Locale.US, "%.1f", averageRating)} ($ratingCount)"
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}