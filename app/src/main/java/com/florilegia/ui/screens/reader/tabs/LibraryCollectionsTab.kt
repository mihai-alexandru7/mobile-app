package com.florilegia.ui.screens.reader.tabs

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.BookCollection
import com.florilegia.data.model.BookFileFormat
import com.florilegia.data.model.LibraryEntry
import com.florilegia.ui.components.BookCarouselCard
import com.florilegia.ui.components.BookCoverImage
import com.florilegia.ui.components.EmptyBox
import com.florilegia.ui.components.OvalBadge

@Composable
fun LibraryCollectionsTab(
    collections: List<BookCollection>,
    libraryEntries: List<LibraryEntry>,
    busy: Boolean,
    onCreateCollection: (String) -> Unit,
    onRenameCollection: (String, String) -> Unit,
    onUpdateCollectionBooks: (String, List<String>) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onReadBook: (LibraryEntry) -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<BookCollection?>(null) }
    var manageTarget by remember { mutableStateOf<BookCollection?>(null) }
    var deleteTarget by remember { mutableStateOf<BookCollection?>(null) }

    val entriesById = remember(libraryEntries) { libraryEntries.associateBy { it.bookId } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${collections.size} collection(s)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = { showCreateDialog = true }, enabled = !busy) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Collection")
            }
        }

        if (collections.isEmpty()) {
            EmptyBox(
                icon = Icons.Filled.CollectionsBookmark,
                title = "No collections yet",
                subtitle = "Organize your purchased books into custom reading shelves and collections.",
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(collections, key = { it.id }) { collection ->
                    val colEntries = collection.bookIds.mapNotNull { entriesById[it] }
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = collection.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    OvalBadge(text = "${colEntries.size} book(s)")
                                }
                                Row {
                                    IconButton(onClick = { renameTarget = collection }, enabled = !busy) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Rename collection")
                                    }
                                    IconButton(onClick = { deleteTarget = collection }, enabled = !busy) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete collection",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }

                            if (colEntries.isEmpty()) {
                                Text(
                                    text = "No books in this collection yet. Add books from your Library below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                )
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(
                                        items = colEntries,
                                        key = { "${collection.id}_${it.bookId}" },
                                    ) { entry ->
                                        BookCarouselCard(
                                            title = entry.title,
                                            subtitle = entry.authorsText,
                                            coverUrl = entry.coverUrl,
                                            cardWidth = 126.dp,
                                            coverHeight = 152.dp,
                                            onClick = { onReadBook(entry) },
                                            footerContent = {
                                                if (entry.progressPercent > 0.0) {
                                                    LinearProgressIndicator(
                                                        progress = { (entry.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = if (entry.progressPercent > 0.0) {
                                                            "${entry.progressPercent.toInt()}%"
                                                        } else {
                                                            "Unread"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (entry.progressPercent > 0.0) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                    )
                                                    OvalBadge(text = BookFileFormat.fromValue(entry.fileFormat).label)
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { manageTarget = collection },
                                enabled = !busy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                            ) {
                                Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add / Remove Books")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CollectionNameDialog(
            title = "New Collection",
            confirmLabel = "Create",
            initialName = "",
            existingCollections = collections,
            editingId = null,
            busy = busy,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateCollection(name)
                showCreateDialog = false
            },
        )
    }

    renameTarget?.let { col ->
        CollectionNameDialog(
            title = "Rename Collection",
            confirmLabel = "Save",
            initialName = col.name,
            existingCollections = collections,
            editingId = col.id,
            busy = busy,
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                onRenameCollection(col.id, name)
                renameTarget = null
            },
        )
    }

    manageTarget?.let { col ->
        var selectedIds by remember(col) { mutableStateOf(col.bookIds.toSet()) }
        AlertDialog(
            onDismissRequest = { manageTarget = null },
            title = { Text("Books in \"${col.name}\"") },
            text = {
                if (libraryEntries.isEmpty()) {
                    Text("You don't have any books in your Library yet.")
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        libraryEntries.forEach { entry ->
                            val checked = entry.bookId in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - entry.bookId else selectedIds + entry.bookId
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedIds = if (isChecked) selectedIds + entry.bookId else selectedIds - entry.bookId
                                    },
                                )
                                BookCoverImage(
                                    coverUrl = entry.coverUrl,
                                    title = entry.title,
                                    modifier = Modifier.width(34.dp).height(48.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = entry.authorsText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCollectionBooks(col.id, selectedIds.toList())
                        manageTarget = null
                    },
                    enabled = !busy && libraryEntries.isNotEmpty(),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { manageTarget = null }) { Text("Cancel") }
            },
        )
    }

    deleteTarget?.let { col ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${col.name}\"?") },
            text = { Text("Books inside this collection will remain safe in your Library.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCollection(col.id)
                        deleteTarget = null
                    },
                    enabled = !busy,
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CollectionNameDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    existingCollections: List<BookCollection>,
    editingId: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(editingId, initialName) { mutableStateOf(initialName) }
    val trimmed = name.trim()
    val duplicate = trimmed.isNotEmpty() && existingCollections.any {
        it.id != editingId && it.name.equals(trimmed, ignoreCase = true)
    }
    val tooLong = trimmed.length > 100
    val errorText = when {
        tooLong -> "Maximum 100 characters."
        duplicate -> "A collection with this name already exists."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Collection Name *") },
                placeholder = { Text("e.g. Favorites, Sci-Fi") },
                singleLine = true,
                isError = errorText != null,
                supportingText = errorText?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(trimmed) },
                enabled = trimmed.isNotEmpty() && errorText == null && !busy,
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}