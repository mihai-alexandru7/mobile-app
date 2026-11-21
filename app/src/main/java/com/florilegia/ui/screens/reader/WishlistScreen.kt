package com.florilegia.ui.screens.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.BookFileFormat
import com.florilegia.data.model.WishlistItem
import com.florilegia.ui.components.BookCard
import com.florilegia.ui.components.EmptyBox
import com.florilegia.ui.components.OvalBadge
import com.florilegia.util.formatBookPrice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    items: List<WishlistItem>,
    ownedBookIds: Set<String>,
    busy: Boolean,
    onBack: () -> Unit,
    onOpenBook: (String) -> Unit,
    onMoveToCart: (WishlistItem) -> Unit,
    onRemove: (String) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Wishlist (${items.size})") },
            )
        },
    ) { innerPadding ->
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                EmptyBox(
                    icon = Icons.Filled.FavoriteBorder,
                    title = "Your Wishlist is empty",
                    subtitle = "Tap the heart icon on any book in the Bookstore to save it for later.",
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            ) {
                items(items, key = { it.bookId }) { item ->
                    val isOwned = item.bookId in ownedBookIds
                    BookCard(
                        title = item.title,
                        subtitle = "${item.authorsText} · ${item.publisherName}",
                        coverUrl = item.coverUrl,
                        onClick = { onOpenBook(item.bookId) },
                        bodyContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OvalBadge(text = BookFileFormat.fromValue(item.fileFormat).label)
                                if (isOwned) {
                                    OvalBadge(text = "Already Owned")
                                }
                            }
                            Text(
                                text = formatBookPrice(item.price),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        footerContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!isOwned) {
                                    Button(
                                        onClick = { onMoveToCart(item) },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Move to Cart")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onRemove(item.bookId) },
                                    enabled = !busy,
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remove")
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}