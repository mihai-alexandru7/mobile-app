package com.florilegia.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.florilegia.data.local.LocalBookStorage
import com.florilegia.data.model.Book
import com.florilegia.data.model.BookCollection
import com.florilegia.data.model.CartItem
import com.florilegia.data.model.LibraryEntry
import com.florilegia.data.model.Review
import com.florilegia.data.model.WishlistItem
import com.florilegia.data.repository.DownloadProgress
import com.florilegia.data.repository.ReaderRepository
import com.florilegia.data.repository.StorageRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BookDownloadState {
    data object NotDownloaded : BookDownloadState
    data class Downloading(val progress: Float) : BookDownloadState
    data object Downloaded : BookDownloadState
}

class ReaderViewModel(
    private val readerUid: String,
    private val readerRepository: ReaderRepository,
    private val storageRepository: StorageRepository,
    private val localBookStorage: LocalBookStorage,
) : ViewModel() {

    val wishlist: StateFlow<List<WishlistItem>> = readerRepository.observeWishlist(readerUid)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cart: StateFlow<List<CartItem>> = readerRepository.observeCart(readerUid)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val library: StateFlow<List<LibraryEntry>> = readerRepository.observeLibrary(readerUid)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val collections: StateFlow<List<BookCollection>> = readerRepository.observeCollections(readerUid)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myReviews: StateFlow<List<Review>> = readerRepository.observeMyReviews(readerUid)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _downloadedIds = MutableStateFlow(localBookStorage.getAllDownloadedBookIds())
    val downloadedIds: StateFlow<Set<String>> = _downloadedIds.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, Float>> = _activeDownloads.asStateFlow()

    private val downloadJobs = mutableMapOf<String, Job>()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    fun refreshDownloadedFiles() {
        _downloadedIds.value = localBookStorage.getAllDownloadedBookIds()
    }

    fun getDownloadState(bookId: String): BookDownloadState {
        val activeProgress = _activeDownloads.value[bookId]
        return when {
            activeProgress != null -> BookDownloadState.Downloading(activeProgress)
            bookId in _downloadedIds.value -> BookDownloadState.Downloaded
            else -> BookDownloadState.NotDownloaded
        }
    }

    fun toggleWishlist(book: Book) {
        val isInWishlist = wishlist.value.any { it.bookId == book.id }
        viewModelScope.launch {
            _busy.value = true
            val res = if (isInWishlist) {
                readerRepository.removeFromWishlist(readerUid, book.id)
            } else {
                readerRepository.addToWishlist(readerUid, book)
            }
            res.onSuccess {
                _feedback.value = if (isInWishlist) {
                    "Removed from Wishlist."
                } else {
                    "Added \"${book.title}\" to Wishlist."
                }
            }.onFailure {
                _feedback.value = it.localizedMessage ?: "Wishlist update failed."
            }
            _busy.value = false
        }
    }

    fun removeFromWishlist(bookId: String) = launchOp("Removed from Wishlist.") {
        readerRepository.removeFromWishlist(readerUid, bookId)
    }

    fun moveWishlistToCart(item: WishlistItem) = launchOp("\"${item.title}\" moved to Cart.") {
        readerRepository.moveWishlistToCart(readerUid, item)
    }

    fun addToCart(book: Book) = launchOp("Added \"${book.title}\" to Cart.") {
        readerRepository.addToCart(readerUid, book)
    }

    fun removeFromCart(bookId: String) = launchOp("Removed from Cart.") {
        readerRepository.removeFromCart(readerUid, bookId)
    }

    fun clearCart() = launchOp("Cart cleared.") {
        readerRepository.clearCart(readerUid, cart.value)
    }

    fun checkout(onSuccess: (purchasedCount: Int) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            readerRepository.checkoutCart(readerUid, cart.value)
                .onSuccess { count ->
                    onSuccess(count)
                }
                .onFailure {
                    _feedback.value = it.localizedMessage ?: "Checkout failed."
                }
            _busy.value = false
        }
    }

    fun downloadBook(entry: LibraryEntry) {
        if (entry.contentStoragePath.isBlank()) {
            _feedback.value = "Book file path is missing."
            return
        }
        if (localBookStorage.isBookDownloaded(entry.bookId, entry.fileFormat)) {
            refreshDownloadedFiles()
            return
        }
        if (downloadJobs[entry.bookId]?.isActive == true) return

        val destFile = localBookStorage.getBookFile(entry.bookId, entry.fileFormat)
        val job = viewModelScope.launch {
            _activeDownloads.value = _activeDownloads.value + (entry.bookId to 0f)
            storageRepository.downloadBookToFile(entry.contentStoragePath, destFile)
                .catch { error ->
                    _activeDownloads.value = _activeDownloads.value - entry.bookId
                    _feedback.value = error.localizedMessage ?: "Download failed for \"${entry.title}\"."
                }
                .collect { progress ->
                    when (progress) {
                        is DownloadProgress.Running -> {
                            _activeDownloads.value = _activeDownloads.value + (entry.bookId to progress.fraction)
                        }
                        is DownloadProgress.Completed -> {
                            _activeDownloads.value = _activeDownloads.value - entry.bookId
                            refreshDownloadedFiles()
                            _feedback.value = "\"${entry.title}\" is now available offline."
                        }
                    }
                }
        }
        downloadJobs[entry.bookId] = job
    }

    fun cancelDownload(bookId: String) {
        downloadJobs.remove(bookId)?.cancel()
        _activeDownloads.value = _activeDownloads.value - bookId
    }

    fun deleteLocalBook(entry: LibraryEntry) {
        cancelDownload(entry.bookId)
        localBookStorage.deleteLocalBook(entry.bookId)
        refreshDownloadedFiles()
        _feedback.value = "Offline copy removed. You still own \"${entry.title}\" in the cloud."
    }

    fun createCollection(name: String, initialBookId: String? = null) = launchOp("Collection created.") {
        readerRepository.createCollection(
            uid = readerUid,
            name = name,
            initialBookIds = listOfNotNull(initialBookId),
        )
    }

    fun updateBookCollections(bookId: String, selectedCollectionIds: Set<String>) =
        launchOp("Book collections updated.") {
            readerRepository.setBookCollectionsMembership(
                uid = readerUid,
                bookId = bookId,
                selectedCollectionIds = selectedCollectionIds,
                allCollections = collections.value,
            )
        }

    fun renameCollection(collectionId: String, newName: String) = launchOp("Collection renamed.") {
        readerRepository.renameCollection(readerUid, collectionId, newName)
    }

    fun updateCollectionBooks(collectionId: String, bookIds: List<String>) = launchOp("Collection updated.") {
        readerRepository.updateCollectionBooks(readerUid, collectionId, bookIds)
    }

    fun deleteCollection(collectionId: String) = launchOp("Collection deleted.") {
        readerRepository.deleteCollection(readerUid, collectionId)
    }

    fun submitOrUpdateReview(
        userName: String,
        bookId: String,
        rating: Long,
        comment: String,
    ) = launchOp("Review saved.") {
        readerRepository.submitOrUpdateReview(readerUid, userName, bookId, rating, comment)
    }

    fun deleteMyReview(review: Review) = launchOp("Review deleted.") {
        readerRepository.deleteMyReview(readerUid, review)
    }

    private fun launchOp(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            block()
                .onSuccess { _feedback.value = successMessage }
                .onFailure { _feedback.value = it.localizedMessage ?: "Operation failed." }
            _busy.value = false
        }
    }
}