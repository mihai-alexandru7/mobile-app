package com.florilegia.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.florilegia.FlorilegiaApplication
import com.florilegia.data.model.User
import com.florilegia.data.model.UserRole
import com.florilegia.ui.screens.account.AccountScreen
import com.florilegia.ui.screens.admin.AdminScreen
import com.florilegia.ui.screens.publisher.PublisherScreen
import com.florilegia.ui.screens.reader.CartScreen
import com.florilegia.ui.screens.reader.LibraryScreen
import com.florilegia.ui.screens.reader.WishlistScreen
import com.florilegia.ui.screens.store.BookDetailScreen
import com.florilegia.ui.screens.store.BookstoreScreen
import com.florilegia.ui.viewmodel.AdminViewModel
import com.florilegia.ui.viewmodel.BookDetailUiState
import com.florilegia.ui.viewmodel.BookstoreViewModel
import com.florilegia.ui.viewmodel.PublisherViewModel
import com.florilegia.ui.viewmodel.ReaderViewModel

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
fun MainWorkspace(
    profile: User?,
    isGuest: Boolean,
    isDarkTheme: Boolean,
    authBusy: Boolean,
    authMessage: String?,
    onClearAuthMessage: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenAuth: () -> Unit,
    onUpdateReaderProfile: (String, String) -> Unit,
    onUpdatePublisherProfile: (String, String?) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as FlorilegiaApplication
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    val role = profile?.role ?: UserRole.READER
    val isAdmin = !isGuest && role == UserRole.ADMINISTRATOR
    val isPublisher = !isGuest && profile is User.Publisher
    val isReader = !isGuest && profile is User.Reader

    var localMessage by remember { mutableStateOf<String?>(null) }

    val bookstoreViewModel: BookstoreViewModel = viewModel(
        factory = viewModelFactory {
            initializer { BookstoreViewModel(app.container.catalogRepository) }
        }
    )

    val readerViewModel: ReaderViewModel? = if (isReader && profile != null) {
        viewModel(
            key = "reader_${profile.userId}",
            factory = viewModelFactory {
                initializer {
                    ReaderViewModel(
                        readerUid = profile.userId,
                        readerRepository = app.container.readerRepository,
                        storageRepository = app.container.storageRepository,
                        localBookStorage = app.container.localBookStorage,
                    )
                }
            }
        )
    } else null

    val adminViewModel: AdminViewModel? = if (isAdmin && profile != null) {
        viewModel(
            key = "admin_${profile.userId}",
            factory = viewModelFactory {
                initializer { AdminViewModel(app.container.adminRepository) }
            }
        )
    } else null

    val publisherViewModel: PublisherViewModel? = if (isPublisher && profile != null) {
        viewModel(
            key = "publisher_${profile.userId}",
            factory = viewModelFactory {
                initializer {
                    PublisherViewModel(
                        publisherId = profile.userId,
                        publisherRepository = app.container.publisherRepository,
                    )
                }
            }
        )
    } else null

    val adminFeedback = adminViewModel?.feedback?.collectAsStateWithLifecycle()?.value
    val publisherFeedback = publisherViewModel?.feedback?.collectAsStateWithLifecycle()?.value
    val readerFeedback = readerViewModel?.feedback?.collectAsStateWithLifecycle()?.value

    LaunchedEffect(authMessage, adminFeedback, publisherFeedback, readerFeedback, localMessage) {
        val msg = localMessage ?: readerFeedback ?: publisherFeedback ?: adminFeedback ?: authMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            localMessage = null
            readerViewModel?.clearFeedback()
            publisherViewModel?.clearFeedback()
            adminViewModel?.clearFeedback()
            onClearAuthMessage()
        }
    }

    val wishlistItems = readerViewModel?.wishlist?.collectAsStateWithLifecycle()?.value.orEmpty()
    val cartItems = readerViewModel?.cart?.collectAsStateWithLifecycle()?.value.orEmpty()
    val libraryEntries = readerViewModel?.library?.collectAsStateWithLifecycle()?.value.orEmpty()

    val navItems = remember(isGuest, role) {
        buildList {
            add(NavItem(Routes.BOOKSTORE, "Bookstore", Icons.Filled.Storefront, Icons.Outlined.Storefront))
            if (!isGuest && role == UserRole.READER) {
                add(NavItem(Routes.LIBRARY, "Library", Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks))
            }
            if (!isGuest && role == UserRole.PUBLISHER) {
                add(NavItem(Routes.PUBLISHER, "Publishing", Icons.Filled.Publish, Icons.Outlined.Publish))
            }
            if (isAdmin) {
                add(NavItem(Routes.ADMIN, "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings))
            }
            add(NavItem(Routes.ACCOUNT, "Account", Icons.Filled.Person, Icons.Outlined.Person))
        }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute != Routes.BOOK_DETAIL &&
            currentRoute != Routes.WISHLIST &&
            currentRoute != Routes.CART

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(Routes.BOOKSTORE) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                )
                            },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.BOOKSTORE,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            composable(Routes.BOOKSTORE) {
                val storeState by bookstoreViewModel.uiState.collectAsStateWithLifecycle()
                BookstoreScreen(
                    uiState = storeState,
                    profile = profile,
                    isGuest = isGuest,
                    wishlistCount = wishlistItems.size,
                    cartCount = cartItems.size,
                    onOpenWishlist = if (isReader) {
                        { navController.navigate(Routes.WISHLIST) }
                    } else null,
                    onOpenCart = if (isReader) {
                        { navController.navigate(Routes.CART) }
                    } else null,
                    onQueryChange = bookstoreViewModel::updateQuery,
                    onApplyFilters = bookstoreViewModel::applyFilters,
                    onClearGenre = bookstoreViewModel::clearGenreFilter,
                    onClearCategory = bookstoreViewModel::clearCategoryFilter,
                    onClearLanguage = bookstoreViewModel::clearLanguageFilter,
                    onClearPrice = bookstoreViewModel::clearPriceFilter,
                    onResetFilters = bookstoreViewModel::resetFilters,
                    onResetAll = bookstoreViewModel::resetAll,
                    onOpenBook = { bookId ->
                        navController.navigate(Routes.bookDetail(bookId))
                    },
                    onOpenAuth = onOpenAuth,
                )
            }

            composable(
                route = Routes.BOOK_DETAIL,
                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
            ) { entry ->
                val bookId = entry.arguments?.getString("bookId").orEmpty()
                val detailState by remember(bookId) {
                    bookstoreViewModel.observeBookDetail(bookId)
                }.collectAsStateWithLifecycle(initialValue = BookDetailUiState(isLoading = true))

                val inCart = cartItems.any { it.bookId == bookId }
                val inWishlist = wishlistItems.any { it.bookId == bookId }
                val inLibrary = libraryEntries.any { it.bookId == bookId }

                BookDetailScreen(
                    uiState = detailState,
                    isGuest = isGuest,
                    canPurchase = isReader,
                    inCart = inCart,
                    inWishlist = inWishlist,
                    inLibrary = inLibrary,
                    onBack = { navController.popBackStack() },
                    onReadSample = {  },
                    onAddToCart = { book ->
                        if (inCart) {
                            navController.navigate(Routes.CART)
                        } else {
                            readerViewModel?.addToCart(book)
                        }
                    },
                    onToggleWishlist = { book ->
                        readerViewModel?.toggleWishlist(book)
                    },
                    onOpenInLibrary = {
                        navController.navigate(Routes.LIBRARY) {
                            popUpTo(Routes.BOOKSTORE) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenAuth = onOpenAuth,
                )
            }

            if (readerViewModel != null && profile is User.Reader) {
                composable(Routes.LIBRARY) {
                    val collections by readerViewModel.collections.collectAsStateWithLifecycle()
                    val myReviews by readerViewModel.myReviews.collectAsStateWithLifecycle()
                    val downloadedIds by readerViewModel.downloadedIds.collectAsStateWithLifecycle()
                    val activeDownloads by readerViewModel.activeDownloads.collectAsStateWithLifecycle()
                    val readerBusy by readerViewModel.busy.collectAsStateWithLifecycle()

                    LibraryScreen(
                        entries = libraryEntries,
                        collections = collections,
                        myReviews = myReviews,
                        downloadedIds = downloadedIds,
                        activeDownloads = activeDownloads,
                        wishlistCount = wishlistItems.size,
                        cartCount = cartItems.size,
                        busy = readerBusy,
                        onOpenWishlist = { navController.navigate(Routes.WISHLIST) },
                        onOpenCart = { navController.navigate(Routes.CART) },
                        onReadBook = { libEntry ->
                            if (libEntry.bookId in downloadedIds) {
                                localMessage = "\"${libEntry.title}\" is ready offline."
                            } else {
                                readerViewModel.downloadBook(libEntry)
                            }
                        },
                        onDownloadBook = readerViewModel::downloadBook,
                        onCancelDownload = readerViewModel::cancelDownload,
                        onDeleteLocalCopy = readerViewModel::deleteLocalBook,
                        onSaveReview = { bId, rating, comment ->
                            readerViewModel.submitOrUpdateReview(
                                userName = profile.displayName,
                                bookId = bId,
                                rating = rating,
                                comment = comment,
                            )
                        },
                        onDeleteReview = readerViewModel::deleteMyReview,
                        onCreateCollection = readerViewModel::createCollection,
                        onRenameCollection = readerViewModel::renameCollection,
                        onUpdateCollectionBooks = readerViewModel::updateCollectionBooks,
                        onDeleteCollection = readerViewModel::deleteCollection,
                        onUpdateBookCollections = readerViewModel::updateBookCollections,
                        onCreateCollectionForBook = { name, bookId ->
                            readerViewModel.createCollection(name, initialBookId = bookId)
                        },
                    )
                }

                composable(Routes.WISHLIST) {
                    val readerBusy by readerViewModel.busy.collectAsStateWithLifecycle()
                    val ownedIds = remember(libraryEntries) {
                        libraryEntries.map { it.bookId }.toSet()
                    }
                    WishlistScreen(
                        items = wishlistItems,
                        ownedBookIds = ownedIds,
                        busy = readerBusy,
                        onBack = { navController.popBackStack() },
                        onOpenBook = { bId -> navController.navigate(Routes.bookDetail(bId)) },
                        onMoveToCart = readerViewModel::moveWishlistToCart,
                        onRemove = readerViewModel::removeFromWishlist,
                    )
                }

                composable(Routes.CART) {
                    val readerBusy by readerViewModel.busy.collectAsStateWithLifecycle()
                    CartScreen(
                        items = cartItems,
                        busy = readerBusy,
                        onBack = { navController.popBackStack() },
                        onOpenBook = { bId -> navController.navigate(Routes.bookDetail(bId)) },
                        onRemove = readerViewModel::removeFromCart,
                        onClearCart = readerViewModel::clearCart,
                        onCheckout = { onPurchased ->
                            readerViewModel.checkout(onSuccess = onPurchased)
                        },
                        onGoToLibrary = {
                            navController.navigate(Routes.LIBRARY) {
                                popUpTo(Routes.BOOKSTORE) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            }

            if (publisherViewModel != null && profile is User.Publisher) {
                composable(Routes.PUBLISHER) {
                    val books by publisherViewModel.books.collectAsStateWithLifecycle()
                    val genres by publisherViewModel.genres.collectAsStateWithLifecycle()
                    val categories by publisherViewModel.categories.collectAsStateWithLifecycle()
                    val languages by publisherViewModel.languages.collectAsStateWithLifecycle()
                    val salesReport by publisherViewModel.salesReport.collectAsStateWithLifecycle()
                    val selectedRange by publisherViewModel.selectedTimeRange.collectAsStateWithLifecycle()
                    val pubBusy by publisherViewModel.busy.collectAsStateWithLifecycle()
                    val uploadState by publisherViewModel.uploadState.collectAsStateWithLifecycle()

                    PublisherScreen(
                        publisherName = profile.displayName,
                        books = books,
                        genres = genres,
                        categories = categories,
                        languages = languages,
                        salesReport = salesReport,
                        selectedTimeRange = selectedRange,
                        busy = pubBusy,
                        uploadState = uploadState,
                        onSelectTimeRange = publisherViewModel::selectTimeRange,
                        onSaveBook = { editingBook, submission, onComplete ->
                            publisherViewModel.saveBook(
                                publisherName = profile.displayName,
                                editingBook = editingBook,
                                submission = submission,
                                onComplete = onComplete,
                            )
                        },
                        onWithdrawBook = publisherViewModel::withdrawBook,
                        onResubmitBook = publisherViewModel::resubmitBook,
                    )
                }
            }

            if (adminViewModel != null && profile != null) {
                composable(Routes.ADMIN) {
                    val books by adminViewModel.books.collectAsStateWithLifecycle()
                    val pendingCount by adminViewModel.pendingBooksCount.collectAsStateWithLifecycle()
                    val genres by adminViewModel.genres.collectAsStateWithLifecycle()
                    val categories by adminViewModel.categories.collectAsStateWithLifecycle()
                    val languages by adminViewModel.languages.collectAsStateWithLifecycle()
                    val genreUsage by adminViewModel.genreUsageCounts.collectAsStateWithLifecycle()
                    val categoryUsage by adminViewModel.categoryUsageCounts.collectAsStateWithLifecycle()
                    val languageUsage by adminViewModel.languageUsageCounts.collectAsStateWithLifecycle()
                    val users by adminViewModel.users.collectAsStateWithLifecycle()
                    val reviews by adminViewModel.reviews.collectAsStateWithLifecycle()
                    val adminBusy by adminViewModel.busy.collectAsStateWithLifecycle()

                    AdminScreen(
                        currentAdminUid = profile.userId,
                        books = books,
                        pendingBooksCount = pendingCount,
                        genres = genres,
                        categories = categories,
                        languages = languages,
                        genreUsageCounts = genreUsage,
                        categoryUsageCounts = categoryUsage,
                        languageUsageCounts = languageUsage,
                        users = users,
                        reviews = reviews,
                        busy = adminBusy,
                        onApproveBook = adminViewModel::approveBook,
                        onRejectBook = adminViewModel::rejectBook,
                        onWithdrawBook = adminViewModel::withdrawBook,
                        onCreateGenre = adminViewModel::createGenre,
                        onUpdateGenre = adminViewModel::updateGenre,
                        onDeleteGenre = adminViewModel::deleteGenre,
                        onCreateCategory = adminViewModel::createCategory,
                        onUpdateCategory = adminViewModel::updateCategory,
                        onDeleteCategory = adminViewModel::deleteCategory,
                        onCreateLanguage = adminViewModel::createLanguage,
                        onUpdateLanguage = adminViewModel::updateLanguage,
                        onDeleteLanguage = adminViewModel::deleteLanguage,
                        onToggleUserActive = adminViewModel::toggleUserActive,
                        onDeleteReview = adminViewModel::deleteReview,
                    )
                }
            }

            composable(Routes.ACCOUNT) {
                AccountScreen(
                    profile = profile,
                    isGuest = isGuest,
                    isDarkTheme = isDarkTheme,
                    busy = authBusy,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenAuth = onOpenAuth,
                    onUpdateReaderProfile = onUpdateReaderProfile,
                    onUpdatePublisherProfile = onUpdatePublisherProfile,
                    onSignOut = onSignOut,
                )
            }
        }
    }
}