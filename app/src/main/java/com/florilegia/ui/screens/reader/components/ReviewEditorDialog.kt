package com.florilegia.ui.screens.reader.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.Review

@Composable
fun ReviewEditorDialog(
    bookTitle: String,
    existingReview: Review?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (rating: Long, comment: String) -> Unit,
    onDelete: ((Review) -> Unit)? = null,
) {
    var rating by remember(existingReview) {
        mutableLongStateOf(existingReview?.rating ?: 5L)
    }
    var comment by remember(existingReview) {
        mutableStateOf(existingReview?.comment.orEmpty())
    }

    val canSubmit = (rating >= 1L || comment.trim().isNotEmpty()) && comment.trim().length <= 2000 && !busy

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingReview == null) "Review \"$bookTitle\"" else "Edit Review",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.Center) {
                        for (star in 1L..5L) {
                            IconButton(
                                onClick = {
                                    rating = if (rating == star) 0L else star
                                }
                            ) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = if (rating == 0L) "No star rating (comment only)" else "$rating / 5 stars",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 2000) comment = it },
                    label = { Text("Your note or review") },
                    placeholder = { Text("Share what you liked or took away from this book...") },
                    minLines = 3,
                    maxLines = 6,
                    supportingText = { Text("${comment.length} / 2000") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existingReview != null && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete(existingReview)
                            onDismiss()
                        },
                        enabled = !busy,
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        onSave(rating, comment.trim())
                        onDismiss()
                    },
                    enabled = canSubmit,
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}