package com.florilegia.ui.screens.store.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.Book
import com.florilegia.data.model.BookFileFormat
import com.florilegia.data.model.authorsDisplay
import com.florilegia.data.model.averageRating
import com.florilegia.ui.components.BookCoverImage
import com.florilegia.ui.components.BookRatingSummary
import com.florilegia.ui.components.OvalBadge
import com.florilegia.util.formatBookPrice
import com.florilegia.util.formatFileSize

@Composable
fun BookDetailHero(book: Book) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        BookCoverImage(
            coverUrl = book.coverUrl,
            title = book.title,
            modifier = Modifier.width(120.dp).height(176.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = book.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = book.authorsDisplay,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            val publisherLine = buildString {
                append("Published by ${book.publisherName}")
                book.publishedYear?.let { append(" · $it") }
            }
            Text(
                text = publisherLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            book.isbn?.takeIf { it.isNotBlank() }?.let { isbn ->
                Text(
                    text = "ISBN: $isbn",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BookRatingSummary(
                averageRating = book.averageRating,
                ratingCount = book.ratingCount,
                emptyText = "No ratings yet",
                verbose = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OvalBadge(
                    text = "${BookFileFormat.fromValue(book.fileFormat).label} · ${formatFileSize(book.fileSizeBytes)}"
                )
                OvalBadge(
                    text = book.languageName,
                    background = MaterialTheme.colorScheme.surfaceContainer,
                    foreground = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = formatBookPrice(book.price),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}