package com.florilegia.ui.screens.store.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.Book
import com.florilegia.data.model.BookFileFormat
import com.florilegia.util.formatBookPrice

@Composable
fun BookDetailActions(
    book: Book,
    isGuest: Boolean,
    canPurchase: Boolean,
    inCart: Boolean,
    inWishlist: Boolean,
    inLibrary: Boolean,
    onReadSample: () -> Unit,
    onAddToCart: () -> Unit,
    onToggleWishlist: () -> Unit,
    onOpenInLibrary: () -> Unit,
    onRequireAuth: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            inLibrary -> {
                Button(
                    onClick = onOpenInLibrary,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Read in Library")
                }
            }
            isGuest || canPurchase -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (isGuest) onRequireAuth() else onAddToCart()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(
                            imageVector = if (inCart) Icons.Filled.Check else Icons.Filled.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            when {
                                inCart -> "In Cart"
                                book.price == 0.0 -> "Get Free Book"
                                else -> "Add to Cart · ${formatBookPrice(book.price)}"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (isGuest) onRequireAuth() else onToggleWishlist()
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(
                            imageVector = if (inWishlist) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (inWishlist) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            else -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Sign in with a Reader account to purchase books or add them to your Wishlist.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        FilledTonalButton(
            onClick = onReadSample,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            val sampleLabel = if (!book.sampleFileFormat.isNullOrBlank()) {
                "Read Free Sample (${BookFileFormat.fromValue(book.sampleFileFormat).label})"
            } else {
                "Read Free Sample"
            }
            Text(sampleLabel)
        }
    }
}