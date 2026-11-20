package com.florilegia.ui.screens.store.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun BookDescriptionCard(
    bookId: String,
    description: String,
) {
    val fullText = remember(description) {
        description.replace("\r\n", "\n").trim()
    }
    val paragraphs = remember(fullText) {
        fullText.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    }
    val firstParagraph = paragraphs.firstOrNull().orEmpty()
    val hasMoreParagraphs = paragraphs.size > 1
    var isExpanded by rememberSaveable(bookId) { mutableStateOf(false) }

    BookDetailSectionCard(
        title = "From the Publisher",
        modifier = Modifier.animateContentSize(),
    ) {
        val visibleText = when {
            fullText.isEmpty() -> "No description provided by the publisher."
            isExpanded || !hasMoreParagraphs -> fullText
            else -> firstParagraph
        }

        Text(
            text = visibleText,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Justify,
            modifier = Modifier.fillMaxWidth(),
        )

        if (hasMoreParagraphs && !isExpanded) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                FilledTonalIconButton(
                    onClick = { isExpanded = true },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Read full description",
                    )
                }
            }
        }
    }
}