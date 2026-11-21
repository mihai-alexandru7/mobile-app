package com.florilegia.ui.screens.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.BookCollection
import com.florilegia.data.model.LibraryEntry
import com.florilegia.data.model.Review
import com.florilegia.ui.screens.reader.tabs.LibraryBooksTab
import com.florilegia.ui.screens.reader.tabs.LibraryCollectionsTab

@Composable
fun LibraryScreen(
    entries: List<LibraryEntry>,
    collections: List<BookCollection>,
    myReviews: List<Review>,
    downloadedIds: Set<String>,
    activeDownloads: Map<String, Float>,
    wishlistCount: Int,
    cartCount: Int,
    busy: Boolean,
    onOpenWishlist: () -> Unit,
    onOpenCart: () -> Unit,
    onReadBook: (LibraryEntry) -> Unit,
    onDownloadBook: (LibraryEntry) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteLocalCopy: (LibraryEntry) -> Unit,
    onSaveReview: (bookId: String, rating: Long, comment: String) -> Unit,
    onDeleteReview: (Review) -> Unit,
    onCreateCollection: (String) -> Unit,
    onRenameCollection: (String, String) -> Unit,
    onUpdateCollectionBooks: (String, List<String>) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onUpdateBookCollections: (bookId: String, selectedCollectionIds: Set<String>) -> Unit,
    onCreateCollectionForBook: (name: String, bookId: String) -> Unit,
) {
    val tabs = listOf(
        "My Books (${entries.size})",
        "Collections (${collections.size})",
    )
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Library",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${downloadedIds.size} offline · ${entries.size} owned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenWishlist) {
                            BadgedBox(
                                badge = {
                                    if (wishlistCount > 0) {
                                        Badge { Text(wishlistCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.FavoriteBorder, contentDescription = "Wishlist")
                            }
                        }
                        IconButton(onClick = onOpenCart) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge { Text(cartCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart")
                            }
                        }
                    }
                }
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label) },
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> LibraryBooksTab(
                entries = entries,
                collections = collections,
                myReviews = myReviews,
                downloadedIds = downloadedIds,
                activeDownloads = activeDownloads,
                busy = busy,
                onReadBook = onReadBook,
                onDownloadBook = onDownloadBook,
                onCancelDownload = onCancelDownload,
                onDeleteLocalCopy = onDeleteLocalCopy,
                onSaveReview = onSaveReview,
                onDeleteReview = onDeleteReview,
                onUpdateBookCollections = onUpdateBookCollections,
                onCreateCollectionForBook = onCreateCollectionForBook,
            )
            1 -> LibraryCollectionsTab(
                collections = collections,
                libraryEntries = entries,
                busy = busy,
                onCreateCollection = onCreateCollection,
                onRenameCollection = onRenameCollection,
                onUpdateCollectionBooks = onUpdateCollectionBooks,
                onDeleteCollection = onDeleteCollection,
                onReadBook = onReadBook,
            )
        }
    }
}