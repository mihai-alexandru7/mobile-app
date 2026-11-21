package com.florilegia.ui.screens.store

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.Book
import com.florilegia.data.model.BookFileFormat
import com.florilegia.data.model.User
import com.florilegia.data.model.authorsDisplay
import com.florilegia.data.model.averageRating
import com.florilegia.domain.BookSortOption
import com.florilegia.ui.components.BookCard
import com.florilegia.ui.components.BookCarousel
import com.florilegia.ui.components.BookCarouselCard
import com.florilegia.ui.components.BookRatingSummary
import com.florilegia.ui.components.EmptyBox
import com.florilegia.ui.components.OvalBadge
import com.florilegia.ui.components.dismissFocusContainer
import com.florilegia.ui.components.rememberOutsideTapFocusController
import com.florilegia.ui.screens.store.components.BookstoreFilterSheet
import com.florilegia.ui.screens.store.components.BookstoreHeader
import com.florilegia.ui.viewmodel.BookstoreUiState
import com.florilegia.util.formatBookPrice

@Composable
fun BookstoreScreen(
    uiState: BookstoreUiState,
    profile: User?,
    isGuest: Boolean,
    onQueryChange: (String) -> Unit,
    onApplyFilters: (
        genreId: String?,
        categoryId: String?,
        languageId: String?,
        minPrice: Double?,
        maxPrice: Double?,
        sortOption: BookSortOption,
    ) -> Unit,
    onClearGenre: () -> Unit,
    onClearCategory: () -> Unit,
    onClearLanguage: () -> Unit,
    onClearPrice: () -> Unit,
    onResetFilters: () -> Unit,
    onResetAll: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenAuth: () -> Unit,
    wishlistCount: Int = 0,
    cartCount: Int = 0,
    onOpenWishlist: (() -> Unit)? = null,
    onOpenCart: (() -> Unit)? = null,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val searchFocusController = rememberOutsideTapFocusController()

    BackHandler(enabled = searchFocusController.isTargetFocused) {
        searchFocusController.focusManager.clearFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .dismissFocusContainer(searchFocusController),
    ) {
        BookstoreHeader(
            uiState = uiState,
            profile = profile,
            isGuest = isGuest,
            searchFocusController = searchFocusController,
            onQueryChange = onQueryChange,
            onOpenFilters = { showFilterSheet = true },
            onClearGenre = onClearGenre,
            onClearCategory = onClearCategory,
            onClearLanguage = onClearLanguage,
            onClearPrice = onClearPrice,
            onResetFilters = onResetFilters,
            onOpenAuth = onOpenAuth,
            wishlistCount = wishlistCount,
            cartCount = cartCount,
            onOpenWishlist = onOpenWishlist,
            onOpenCart = onOpenCart,
        )

        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            uiState.errorMessage != null -> {
                EmptyBox(
                    icon = Icons.Filled.MenuBook,
                    title = "Could not load bookstore",
                    subtitle = uiState.errorMessage,
                )
            }
            uiState.allBooks.isEmpty() -> {
                EmptyBox(
                    icon = Icons.Filled.MenuBook,
                    title = "Catalog is empty",
                    subtitle = "Books approved by administrators will appear here shortly.",
                )
            }
            uiState.filteredBooks.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        EmptyBox(
                            icon = Icons.Filled.Search,
                            title = "No matching books",
                            subtitle = "Try adjusting your search keywords or active filters.",
                        )
                    }
                    Button(
                        onClick = onResetAll,
                        modifier = Modifier.padding(bottom = 28.dp),
                    ) {
                        Text("Reset Search & Filters")
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!uiState.filter.hasActiveSearchOrFilters) {
                        if (uiState.newReleases.isNotEmpty()) {
                            item {
                                StoreBookCarousel(
                                    title = "New Releases",
                                    books = uiState.newReleases,
                                    onOpenBook = onOpenBook,
                                )
                            }
                        }
                        if (uiState.topPicks.isNotEmpty()) {
                            item {
                                StoreBookCarousel(
                                    title = "Top Picks",
                                    books = uiState.topPicks,
                                    onOpenBook = onOpenBook,
                                )
                            }
                        }
                        if (uiState.bestSellers.isNotEmpty()) {
                            item {
                                StoreBookCarousel(
                                    title = "Best Sellers",
                                    books = uiState.bestSellers,
                                    onOpenBook = onOpenBook,
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (uiState.filter.hasActiveSearchOrFilters) {
                                "Results (${uiState.filteredBooks.size})"
                            } else {
                                "All Books (${uiState.filteredBooks.size})"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }

                    items(uiState.filteredBooks, key = { it.id }) { book ->
                        BookCard(
                            title = book.title,
                            subtitle = "${book.authorsDisplay} · ${book.publisherName}",
                            coverUrl = book.coverUrl,
                            coverWidth = 68.dp,
                            coverHeight = 98.dp,
                            onClick = { onOpenBook(book.id) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                            bodyContent = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OvalBadge(text = BookFileFormat.fromValue(book.fileFormat).label)
                                    OvalBadge(
                                        text = book.languageCode.uppercase(),
                                        background = MaterialTheme.colorScheme.surfaceContainer,
                                        foreground = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (book.ratingCount > 0L) {
                                        Spacer(modifier = Modifier.width(2.dp))
                                        BookRatingSummary(
                                            averageRating = book.averageRating,
                                            ratingCount = book.ratingCount,
                                        )
                                    }
                                }
                                Text(
                                    text = formatBookPrice(book.price),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        BookstoreFilterSheet(
            currentFilter = uiState.filter,
            genres = uiState.genres,
            categories = uiState.categories,
            languages = uiState.languages,
            onDismiss = { showFilterSheet = false },
            onReset = onResetFilters,
            onApply = onApplyFilters,
        )
    }
}

@Composable
private fun StoreBookCarousel(
    title: String,
    books: List<Book>,
    onOpenBook: (String) -> Unit,
) {
    BookCarousel(
        title = title,
        items = books,
        key = { "${title}_${it.id}" },
    ) { book ->
        BookCarouselCard(
            title = book.title,
            subtitle = book.authorsDisplay,
            coverUrl = book.coverUrl,
            onClick = { onOpenBook(book.id) },
            footerContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatBookPrice(book.price),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    OvalBadge(text = BookFileFormat.fromValue(book.fileFormat).label)
                }
            },
        )
    }
}