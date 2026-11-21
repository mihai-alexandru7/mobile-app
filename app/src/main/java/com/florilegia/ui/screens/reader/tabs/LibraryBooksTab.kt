package com.florilegia.ui.screens.reader.tabs

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.florilegia.data.model.Review
import com.florilegia.ui.components.BookCard
import com.florilegia.ui.components.BookCarousel
import com.florilegia.ui.components.BookCarouselCard
import com.florilegia.ui.components.EmptyBox
import com.florilegia.ui.components.OvalBadge
import com.florilegia.ui.components.SearchField
import com.florilegia.ui.components.dismissFocusContainer
import com.florilegia.ui.components.rememberOutsideTapFocusController
import com.florilegia.ui.screens.reader.components.ReviewEditorDialog
import com.florilegia.ui.theme.StatusNeutralBackground
import com.florilegia.ui.theme.StatusNeutralText
import com.florilegia.ui.theme.StatusSuccessBackground
import com.florilegia.ui.theme.StatusSuccessText
import com.florilegia.ui.viewmodel.BookDownloadState
import com.florilegia.util.formatFileSize

@Composable
fun LibraryBooksTab(
    entries: List<LibraryEntry>,
    collections: List<BookCollection>,
    myReviews: List<Review>,
    downloadedIds: Set<String>,
    activeDownloads: Map<String, Float>,
    busy: Boolean,
    onReadBook: (LibraryEntry) -> Unit,
    onDownloadBook: (LibraryEntry) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteLocalCopy: (LibraryEntry) -> Unit,
    onSaveReview: (bookId: String, rating: Long, comment: String) -> Unit,
    onDeleteReview: (Review) -> Unit,
    onUpdateBookCollections: (bookId: String, selectedCollectionIds: Set<String>) -> Unit,
    onCreateCollectionForBook: (name: String, bookId: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var reviewTarget by remember { mutableStateOf<LibraryEntry?>(null) }
    var collectionTarget by remember { mutableStateOf<LibraryEntry?>(null) }
    var removeOfflineTarget by remember { mutableStateOf<LibraryEntry?>(null) }
    val searchFocusController = rememberOutsideTapFocusController()

    BackHandler(enabled = searchFocusController.isTargetFocused) {
        searchFocusController.focusManager.clearFocus()
    }

    val reviewsByBook = remember(myReviews) { myReviews.associateBy { it.bookId } }

    val filtered = remember(entries, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) entries
        else entries.filter {
            it.title.lowercase().contains(q) ||
                    it.authorsText.lowercase().contains(q) ||
                    it.publisherName.lowercase().contains(q)
        }
    }

    val continueReading = remember(entries) {
        entries.filter { it.lastReadAt != null || it.progressPercent > 0.0 }.take(6)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dismissFocusContainer(searchFocusController),
    ) {
        SearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = "Search your library...",
            focusController = searchFocusController,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )

        if (filtered.isEmpty()) {
            EmptyBox(
                icon = if (entries.isEmpty()) Icons.Filled.LibraryBooks else Icons.Filled.Search,
                title = if (entries.isEmpty()) "Your Library is empty" else "No books match \"${query.trim()}\"",
                subtitle = if (entries.isEmpty()) {
                    "Purchased books will appear here and can be downloaded for offline reading."
                } else {
                    "Try a different search query or clear the search bar."
                },
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (query.isBlank() && continueReading.isNotEmpty()) {
                    item {
                        BookCarousel(
                            title = "Continue Reading",
                            items = continueReading,
                            key = { "continue_${it.bookId}" },
                        ) { entry ->
                            BookCarouselCard(
                                title = entry.title,
                                subtitle = entry.authorsText,
                                coverUrl = entry.coverUrl,
                                onClick = { onReadBook(entry) },
                                footerContent = {
                                    LinearProgressIndicator(
                                        progress = { (entry.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${entry.progressPercent.toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        OvalBadge(text = BookFileFormat.fromValue(entry.fileFormat).label)
                                    }
                                },
                            )
                        }
                    }
                }

                items(filtered, key = { it.bookId }) { entry ->
                    val downloadProgress = activeDownloads[entry.bookId]
                    val downloadState = when {
                        downloadProgress != null -> BookDownloadState.Downloading(downloadProgress)
                        entry.bookId in downloadedIds -> BookDownloadState.Downloaded
                        else -> BookDownloadState.NotDownloaded
                    }
                    val existingReview = reviewsByBook[entry.bookId]
                    val memberCollectionCount = collections.count { entry.bookId in it.bookIds }

                    BookCard(
                        title = entry.title,
                        subtitle = "${entry.authorsText} · ${entry.publisherName}",
                        coverUrl = entry.coverUrl,
                        onClick = { onReadBook(entry) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                        bodyContent = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OvalBadge(text = BookFileFormat.fromValue(entry.fileFormat).label)
                                when (downloadState) {
                                    BookDownloadState.Downloaded -> OvalBadge(
                                        text = "Offline Ready",
                                        background = StatusSuccessBackground,
                                        foreground = StatusSuccessText,
                                    )
                                    is BookDownloadState.Downloading -> OvalBadge(
                                        text = "Downloading ${(downloadState.progress * 100).toInt()}%"
                                    )
                                    BookDownloadState.NotDownloaded -> OvalBadge(
                                        text = formatFileSize(entry.fileSizeBytes),
                                        background = StatusNeutralBackground,
                                        foreground = StatusNeutralText,
                                    )
                                }
                            }

                            if (downloadState is BookDownloadState.Downloading) {
                                LinearProgressIndicator(
                                    progress = { downloadState.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { (entry.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = if (entry.progressPercent > 0.0) {
                                        "${entry.progressPercent.toInt()}% read"
                                    } else {
                                        "Not started"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        footerContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Button(
                                        onClick = { onReadBook(entry) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (entry.progressPercent > 0.0) "Continue" else "Read")
                                    }

                                    when (downloadState) {
                                        BookDownloadState.NotDownloaded -> {
                                            IconButton(onClick = { onDownloadBook(entry) }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Download,
                                                    contentDescription = "Download for offline reading",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        is BookDownloadState.Downloading -> {
                                            TextButton(onClick = { onCancelDownload(entry.bookId) }) {
                                                Text("Cancel")
                                            }
                                        }
                                        BookDownloadState.Downloaded -> {
                                            IconButton(onClick = { removeOfflineTarget = entry }) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Remove offline download",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { collectionTarget = entry },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "Add to collection", maxLines = 1, overflow = TextOverflow.Ellipsis,)
                                    }

                                    OutlinedButton(
                                        onClick = { reviewTarget = entry },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (existingReview != null) {
                                                if (existingReview.rating > 0L) "★ ${existingReview.rating}" else "Edit Note"
                                            } else {
                                                "Review"
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    collectionTarget?.let { entry ->
        BookCollectionsDialog(
            entry = entry,
            collections = collections,
            busy = busy,
            onDismiss = { collectionTarget = null },
            onSave = { selectedIds ->
                onUpdateBookCollections(entry.bookId, selectedIds)
                collectionTarget = null
            },
            onCreateCollection = { name ->
                onCreateCollectionForBook(name, entry.bookId)
            },
        )
    }

    reviewTarget?.let { entry ->
        ReviewEditorDialog(
            bookTitle = entry.title,
            existingReview = reviewsByBook[entry.bookId],
            busy = busy,
            onDismiss = { reviewTarget = null },
            onSave = { rating, comment ->
                onSaveReview(entry.bookId, rating, comment)
            },
            onDelete = onDeleteReview,
        )
    }

    removeOfflineTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { removeOfflineTarget = null },
            icon = { Icon(Icons.Filled.OfflinePin, contentDescription = null) },
            title = { Text("Remove Offline Copy?") },
            text = {
                Text("This removes the local file for \"${entry.title}\" to free up storage. You still own the book and can download it again anytime.")
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteLocalCopy(entry)
                    removeOfflineTarget = null
                }) { Text("Remove File") }
            },
            dismissButton = {
                TextButton(onClick = { removeOfflineTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BookCollectionsDialog(
    entry: LibraryEntry,
    collections: List<BookCollection>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
    onCreateCollection: (String) -> Unit,
) {
    var selectedCollectionIds by remember(entry.bookId) {
        mutableStateOf(collections.filter { entry.bookId in it.bookIds }.map { it.id }.toSet())
    }
    var knownCollectionIds by remember(entry.bookId) {
        mutableStateOf(collections.map { it.id }.toSet())
    }
    var newCollectionName by remember(entry.bookId) { mutableStateOf("") }

    LaunchedEffect(collections) {
        val currentIds = collections.map { it.id }.toSet()
        val newlyAddedWithBook = collections.filter {
            it.id !in knownCollectionIds && entry.bookId in it.bookIds
        }
        if (newlyAddedWithBook.isNotEmpty()) {
            selectedCollectionIds = selectedCollectionIds + newlyAddedWithBook.map { it.id }
        }
        knownCollectionIds = currentIds
    }

    val trimmedNew = newCollectionName.trim()
    val duplicateName = trimmedNew.isNotEmpty() && collections.any {
        it.name.equals(trimmedNew, ignoreCase = true)
    }
    val canCreateNew = trimmedNew.isNotEmpty() && trimmedNew.length <= 100 && !duplicateName && !busy

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Collections for \"${entry.title}\"",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (collections.isEmpty()) {
                    Text(
                        text = "No collections yet. Create one below to organize this book:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    collections.forEach { col ->
                        val checked = col.id in selectedCollectionIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCollectionIds = if (checked) {
                                        selectedCollectionIds - col.id
                                    } else {
                                        selectedCollectionIds + col.id
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedCollectionIds = if (isChecked) {
                                        selectedCollectionIds + col.id
                                    } else {
                                        selectedCollectionIds - col.id
                                    }
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = col.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${col.bookIds.size} book(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newCollectionName,
                        onValueChange = { newCollectionName = it },
                        label = { Text("New collection") },
                        placeholder = { Text("e.g. Favorites") },
                        singleLine = true,
                        isError = duplicateName || trimmedNew.length > 100,
                        supportingText = when {
                            trimmedNew.length > 100 -> { { Text("Max 100 chars") } }
                            duplicateName -> { { Text("Already exists") } }
                            else -> null
                        },
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(
                        onClick = {
                            onCreateCollection(trimmedNew)
                            newCollectionName = ""
                        },
                        enabled = canCreateNew,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Create and add to collection")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedCollectionIds) },
                enabled = !busy && collections.isNotEmpty(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}