package com.florilegia.ui.screens.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.BookFileFormat
import com.florilegia.data.model.CartItem
import com.florilegia.ui.components.BookCard
import com.florilegia.ui.components.EmptyBox
import com.florilegia.ui.components.OvalBadge
import com.florilegia.util.formatBookPrice
import com.florilegia.util.formatPrice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    items: List<CartItem>,
    busy: Boolean,
    onBack: () -> Unit,
    onOpenBook: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearCart: () -> Unit,
    onCheckout: (onPurchased: (Int) -> Unit) -> Unit,
    onGoToLibrary: () -> Unit,
) {
    var purchasedCount by remember { mutableStateOf<Int?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val totalAmount = remember(items) { items.sumOf { it.price } }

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
                title = { Text("Cart (${items.size})") },
                actions = {
                    if (items.isNotEmpty()) {
                        TextButton(onClick = { confirmClear = true }, enabled = !busy) {
                            Text("Clear")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (items.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total (${items.size} book${if (items.size == 1) "" else "s"})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = formatPrice(totalAmount),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Button(
                            onClick = {
                                onCheckout { count -> purchasedCount = count }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Complete Purchase · ${formatPrice(totalAmount)}")
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                EmptyBox(
                    icon = Icons.Filled.ShoppingCart,
                    title = "Your Cart is empty",
                    subtitle = "Explore the Bookstore to add digital books to your cart.",
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            ) {
                items(items, key = { it.bookId }) { item ->
                    BookCard(
                        title = item.title,
                        subtitle = "${item.authorsText} · ${item.publisherName}",
                        coverUrl = item.coverUrl,
                        onClick = { onOpenBook(item.bookId) },
                        bodyContent = {
                            OvalBadge(text = BookFileFormat.fromValue(item.fileFormat).label)
                            Text(
                                text = formatBookPrice(item.price),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        trailingContent = {
                            IconButton(onClick = { onRemove(item.bookId) }, enabled = !busy) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove from Cart",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        },
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear Cart?") },
            text = { Text("Remove all ${items.size} book(s) from your cart?") },
            confirmButton = {
                Button(onClick = {
                    onClearCart()
                    confirmClear = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }

    purchasedCount?.let { count ->
        AlertDialog(
            onDismissRequest = { purchasedCount = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
            },
            title = { Text("Purchase Complete!") },
            text = {
                Text("$count book${if (count == 1) "" else "s"} added to your Library. You can download them anytime for offline reading.")
            },
            confirmButton = {
                Button(onClick = {
                    purchasedCount = null
                    onGoToLibrary()
                }) { Text("Go to Library") }
            },
            dismissButton = {
                TextButton(onClick = {
                    purchasedCount = null
                    onBack()
                }) { Text("Continue Browsing") }
            },
        )
    }
}