package com.florilegia.ui.screens.store.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.User
import com.florilegia.domain.BookSortOption
import com.florilegia.ui.components.OutsideTapFocusController
import com.florilegia.ui.components.OvalBadge
import com.florilegia.ui.components.SearchField
import com.florilegia.ui.viewmodel.BookstoreUiState
import com.florilegia.util.formatPrice

@Composable
fun BookstoreHeader(
    uiState: BookstoreUiState,
    profile: User?,
    isGuest: Boolean,
    searchFocusController: OutsideTapFocusController? = null,
    onQueryChange: (String) -> Unit,
    onOpenFilters: () -> Unit,
    onClearGenre: () -> Unit,
    onClearCategory: () -> Unit,
    onClearLanguage: () -> Unit,
    onClearPrice: () -> Unit,
    onResetFilters: () -> Unit,
    onOpenAuth: () -> Unit,
    wishlistCount: Int = 0,
    cartCount: Int = 0,
    onOpenWishlist: (() -> Unit)? = null,
    onOpenCart: (() -> Unit)? = null,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Florilegia",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isGuest || profile == null) {
                            "Explore digital books & free samples"
                        } else {
                            "Welcome, ${profile.displayName}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isGuest) {
                    OutlinedButton(onClick = onOpenAuth) {
                        Text("Sign In")
                    }
                } else if (onOpenWishlist != null && onOpenCart != null) {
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(
                    query = uiState.filter.query,
                    onQueryChange = onQueryChange,
                    placeholder = "Search title, author, publisher...",
                    focusController = searchFocusController,
                    modifier = Modifier.weight(1f),
                )

                FilledTonalIconButton(
                    onClick = onOpenFilters,
                    modifier = Modifier.size(52.dp),
                ) {
                    BadgedBox(
                        badge = {
                            if (uiState.filter.activeFilterCount > 0) {
                                Badge { Text(uiState.filter.activeFilterCount.toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Filled.FilterList, contentDescription = "Filter & Sort")
                    }
                }
            }

            if (uiState.filter.activeFilterCount > 0) {
                val activeGenre = uiState.genres.firstOrNull { it.id == uiState.filter.genreId }?.name
                val activeCat = uiState.categories.firstOrNull { it.id == uiState.filter.categoryId }?.name
                val activeLang = uiState.languages.firstOrNull { it.id == uiState.filter.languageId }?.name

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (activeGenre != null) {
                        item {
                            RemovableFilterChip(label = activeGenre, onRemove = onClearGenre)
                        }
                    }
                    if (activeCat != null) {
                        item {
                            RemovableFilterChip(label = activeCat, onRemove = onClearCategory)
                        }
                    }
                    if (activeLang != null) {
                        item {
                            RemovableFilterChip(label = activeLang, onRemove = onClearLanguage)
                        }
                    }
                    if (uiState.filter.minPrice != null || uiState.filter.maxPrice != null) {
                        val minLabel = uiState.filter.minPrice?.let { formatPrice(it) } ?: "$0"
                        val maxLabel = uiState.filter.maxPrice?.let { formatPrice(it) } ?: "Any"
                        item {
                            RemovableFilterChip(label = "$minLabel – $maxLabel", onRemove = onClearPrice)
                        }
                    }
                    if (uiState.filter.sortOption != BookSortOption.NEWEST) {
                        item {
                            OvalBadge(text = "Sort: ${uiState.filter.sortOption.label}")
                        }
                    }
                    item {
                        TextButton(onClick = onResetFilters) {
                            Text("Clear all")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemovableFilterChip(
    label: String,
    onRemove: () -> Unit,
) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label) },
        trailingIcon = {
            Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
        },
    )
}