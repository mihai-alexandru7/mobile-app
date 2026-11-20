package com.florilegia.ui.screens.store

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.Book
import com.florilegia.data.model.authorsDisplay
import com.florilegia.ui.components.ReviewCard
import com.florilegia.ui.components.EmptyBox
import com.florilegia.ui.screens.store.components.BookDescriptionCard
import com.florilegia.ui.screens.store.components.BookDetailActions
import com.florilegia.ui.screens.store.components.BookDetailHero
import com.florilegia.ui.screens.store.components.BookDetailSectionCard
import com.florilegia.ui.screens.store.components.BookGenresCard
import com.florilegia.ui.screens.store.components.SamplePreviewSheet
import com.florilegia.ui.viewmodel.BookDetailUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    uiState: BookDetailUiState,
    isGuest: Boolean,
    canPurchase: Boolean,
    inCart: Boolean = false,
    inWishlist: Boolean = false,
    inLibrary: Boolean = false,
    onBack: () -> Unit,
    onReadSample: (Book) -> Unit,
    onAddToCart: (Book) -> Unit,
    onToggleWishlist: (Book) -> Unit,
    onOpenInLibrary: (Book) -> Unit,
    onOpenAuth: () -> Unit,
) {
    var showGuestPrompt by remember { mutableStateOf(false) }
    var samplePreviewBook by remember { mutableStateOf<Book?>(null) }

    val book = uiState.book
    val scrollState = rememberScrollState()
    val showCollapsedTitle by remember {
        derivedStateOf { scrollState.value > 24 }
    }
    val topBarColor by animateColorAsState(
        targetValue = if (showCollapsedTitle) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.background
        },
        label = "bookDetailTopBarColor",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarColor,
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        AnimatedVisibility(
                            visible = showCollapsedTitle && book != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            if (book != null) {
                                Column {
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = book.authorsDisplay,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    },
                )
                if (showCollapsedTitle) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            uiState.errorMessage != null || book == null -> {
                Box(Modifier.fillMaxSize().padding(innerPadding)) {
                    EmptyBox(
                        icon = Icons.Filled.MenuBook,
                        title = "Book unavailable",
                        subtitle = uiState.errorMessage ?: "This book could not be found or is no longer listed.",
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(scrollState)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    BookDetailHero(book = book)

                    BookDetailActions(
                        book = book,
                        isGuest = isGuest,
                        canPurchase = canPurchase,
                        inCart = inCart,
                        inWishlist = inWishlist,
                        inLibrary = inLibrary,
                        onReadSample = {
                            onReadSample(book)
                            samplePreviewBook = book
                        },
                        onAddToCart = { onAddToCart(book) },
                        onToggleWishlist = { onToggleWishlist(book) },
                        onOpenInLibrary = { onOpenInLibrary(book) },
                        onRequireAuth = { showGuestPrompt = true },
                    )

                    BookGenresCard(genreNames = uiState.genreNames)

                    BookDescriptionCard(
                        bookId = book.id,
                        description = book.description,
                    )

                    BookDetailSectionCard(title = "Reader Reviews (${uiState.reviews.size})") {
                        if (uiState.reviews.isEmpty()) {
                            Text(
                                text = "No reviews yet. Readers who own this book can rate and review it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                uiState.reviews.forEach { review ->
                                    ReviewCard(review = review)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGuestPrompt) {
        AlertDialog(
            onDismissRequest = { showGuestPrompt = false },
            title = { Text("Sign In Required") },
            text = {
                Text("Sign in or create a Reader account to add books to your Cart or Wishlist and read full editions.")
            },
            confirmButton = {
                Button(onClick = {
                    showGuestPrompt = false
                    onOpenAuth()
                }) { Text("Sign In / Sign Up") }
            },
            dismissButton = {
                TextButton(onClick = { showGuestPrompt = false }) { Text("Not now") }
            },
        )
    }

    samplePreviewBook?.let { previewBook ->
        SamplePreviewSheet(
            book = previewBook,
            onDismiss = { samplePreviewBook = null },
        )
    }
}