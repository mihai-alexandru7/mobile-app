package com.florilegia.data.repository

import com.florilegia.data.model.Book
import com.florilegia.data.model.BookCollection
import com.florilegia.data.model.BookFileFormat
import com.florilegia.data.model.BookStatus
import com.florilegia.data.model.CartItem
import com.florilegia.data.model.LibraryEntry
import com.florilegia.data.model.Review
import com.florilegia.data.model.WishlistItem
import com.florilegia.data.model.authorsDisplay
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ReaderRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    private fun requireReaderUid(expectedUid: String): String {
        val current = auth.currentUser?.uid ?: throw IllegalStateException("Reader sign-in required.")
        require(current == expectedUid) { "Account mismatch. Please sign in again." }
        return current
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeWishlist(uid: String): Flow<List<WishlistItem>> =
        userDoc(uid).collection("wishlist").snapshots().map { snap ->
            snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.addedAt?.seconds ?: 0L }
        }

    fun observeCart(uid: String): Flow<List<CartItem>> =
        userDoc(uid).collection("cart").snapshots().map { snap ->
            snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.addedAt?.seconds ?: 0L }
        }

    fun observeLibrary(uid: String): Flow<List<LibraryEntry>> =
        userDoc(uid).collection("library").snapshots().map { snap ->
            snap.toObjects(LibraryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.lastReadAt?.seconds ?: it.acquiredAt?.seconds ?: 0L }
        }

    fun observeCollections(uid: String): Flow<List<BookCollection>> =
        userDoc(uid).collection("collections").snapshots().map { snap ->
            snap.toObjects(BookCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name.lowercase() }
        }

    fun observeMyReviews(uid: String): Flow<List<Review>> =
        db.collection("reviews")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            }

    suspend fun addToWishlist(uid: String, book: Book): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        val wishRef = userDoc(uid).collection("wishlist").document(book.id)
        if (!wishRef.get().await().exists()) {
            wishRef.set(bookToCartOrWishlistMap(book)).await()
        }
        Unit
    }

    suspend fun removeFromWishlist(uid: String, bookId: String): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        userDoc(uid).collection("wishlist").document(bookId).delete().await()
        Unit
    }

    suspend fun addToCart(uid: String, book: Book): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        require(book.status == BookStatus.APPROVED.value) {
            "This book is currently unavailable for purchase."
        }
        val libRef = userDoc(uid).collection("library").document(book.id)
        require(!libRef.get().await().exists()) {
            "You already own this book in your Library."
        }
        val cartRef = userDoc(uid).collection("cart").document(book.id)
        if (!cartRef.get().await().exists()) {
            cartRef.set(bookToCartOrWishlistMap(book)).await()
        }
        Unit
    }

    suspend fun moveWishlistToCart(uid: String, item: WishlistItem): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        val libRef = userDoc(uid).collection("library").document(item.bookId)
        val cartRef = userDoc(uid).collection("cart").document(item.bookId)
        val wishRef = userDoc(uid).collection("wishlist").document(item.bookId)

        val alreadyOwned = libRef.get().await().exists()
        val alreadyInCart = cartRef.get().await().exists()

        val batch = db.batch()
        if (!alreadyOwned && !alreadyInCart) {
            batch.set(
                cartRef,
                mapOf(
                    "bookId" to item.bookId,
                    "publisherId" to item.publisherId.take(128).ifBlank { "publisher" },
                    "title" to item.title.trim().take(255).ifBlank { "Book" },
                    "authorsText" to item.authorsText.trim().take(300).ifBlank { "Unknown Author" },
                    "publisherName" to item.publisherName.trim().take(200).ifBlank { "Publisher" },
                    "price" to item.price.coerceIn(0.0, 10000.0),
                    "coverUrl" to item.coverUrl.take(1500),
                    "fileFormat" to BookFileFormat.fromValue(item.fileFormat).value,
                    "addedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        batch.delete(wishRef)
        batch.commit().await()
        Unit
    }

    suspend fun removeFromCart(uid: String, bookId: String): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        userDoc(uid).collection("cart").document(bookId).delete().await()
        Unit
    }

    suspend fun clearCart(uid: String, cartItems: List<CartItem>): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        if (cartItems.isEmpty()) return@runCatchingExceptCancel Unit
        val batch = db.batch()
        cartItems.forEach { item ->
            batch.delete(userDoc(uid).collection("cart").document(item.bookId))
        }
        batch.commit().await()
        Unit
    }

    suspend fun checkoutCart(uid: String, cartItems: List<CartItem>): Result<Int> = runCatchingExceptCancel {
        requireReaderUid(uid)
        require(cartItems.isNotEmpty()) { "Your cart is empty." }
        require(cartItems.size <= 50) { "You can purchase at most 50 books in a single order." }

        val freshBooks = mutableListOf<Book>()
        val alreadyOwnedBookIds = mutableSetOf<String>()

        for (item in cartItems) {
            val libSnap = userDoc(uid).collection("library").document(item.bookId).get().await()
            if (libSnap.exists()) {
                alreadyOwnedBookIds += item.bookId
                continue
            }
            val bookSnap = db.collection("books").document(item.bookId).get().await()
            val book = bookSnap.toObject(Book::class.java)
                ?: throw IllegalStateException("\"${item.title}\" is no longer available.")
            require(book.status == BookStatus.APPROVED.value) {
                "\"${book.title}\" is no longer available for sale. Remove it from your cart to proceed."
            }
            freshBooks += book
        }

        if (freshBooks.isEmpty()) {
            val cleanupBatch = db.batch()
            cartItems.forEach { item ->
                cleanupBatch.delete(userDoc(uid).collection("cart").document(item.bookId))
            }
            cleanupBatch.commit().await()
            throw IllegalStateException("All books in your cart were already in your Library.")
        }

        val orderId = "order_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val orderRef = db.collection("orders").document(orderId)

        val orderItems = freshBooks.map { book ->
            mapOf(
                "bookId" to book.id,
                "publisherId" to book.publisherId,
                "title" to book.title.take(255),
                "priceAtPurchase" to book.price,
            )
        }
        val totalAmount = freshBooks.sumOf { it.price }
        val publisherIds = freshBooks.map { it.publisherId }.distinct()
        val bookIds = freshBooks.map { it.id }.distinct()

        val batch = db.batch()
        batch.set(
            orderRef,
            mapOf(
                "userId" to uid,
                "bookIds" to bookIds,
                "publisherIds" to publisherIds,
                "items" to orderItems,
                "totalAmount" to totalAmount,
                "status" to "paid",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )

        freshBooks.forEach { book ->
            val libRef = userDoc(uid).collection("library").document(book.id)
            batch.set(
                libRef,
                mapOf(
                    "bookId" to book.id,
                    "title" to book.title.trim().take(255).ifBlank { "Book" },
                    "authorsText" to book.authorsDisplay.trim().take(300),
                    "publisherName" to book.publisherName.trim().take(200).ifBlank { "Publisher" },
                    "coverUrl" to book.coverUrl.take(1500),
                    "fileFormat" to BookFileFormat.fromValue(book.fileFormat).value,
                    "contentStoragePath" to book.contentStoragePath.take(500),
                    "fileSizeBytes" to book.fileSizeBytes.coerceAtLeast(0L),
                    "lastChapterIndex" to 0L,
                    "lastPageIndex" to 0L,
                    "progressPercent" to 0.0,
                    "zoomScale" to 1.0,
                    "bookmarkedPages" to emptyList<Long>(),
                    "acquiredAt" to FieldValue.serverTimestamp(),
                    "lastReadAt" to null,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("books").document(book.id),
                mapOf(
                    "salesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        cartItems.forEach { item ->
            batch.delete(userDoc(uid).collection("cart").document(item.bookId))
            batch.delete(userDoc(uid).collection("wishlist").document(item.bookId))
        }

        batch.commit().await()
        freshBooks.size
    }

    suspend fun saveReadingProgress(
        uid: String,
        bookId: String,
        chapterIndex: Long,
        pageIndex: Long,
        progressPercent: Double,
        zoomScale: Double,
        bookmarkedPages: List<Long>,
    ): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        userDoc(uid).collection("library").document(bookId).update(
            mapOf(
                "lastChapterIndex" to chapterIndex.coerceIn(0L, 1000L),
                "lastPageIndex" to pageIndex.coerceIn(0L, 20000L),
                "progressPercent" to progressPercent.coerceIn(0.0, 100.0),
                "zoomScale" to zoomScale.coerceIn(0.5, 3.0),
                "bookmarkedPages" to bookmarkedPages.distinct().sorted().take(500),
                "lastReadAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }

    suspend fun createCollection(
        uid: String,
        name: String,
        initialBookIds: List<String> = emptyList(),
    ): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        val trimmed = name.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= 100) {
            "Collection name must be between 1 and 100 characters."
        }
        val existing = userDoc(uid).collection("collections").get().await()
            .toObjects(BookCollection::class.java)
        require(existing.none { it.name.equals(trimmed, ignoreCase = true) }) {
            "Collection \"$trimmed\" already exists."
        }
        val id = "col_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        userDoc(uid).collection("collections").document(id).set(
            mapOf(
                "name" to trimmed,
                "bookIds" to initialBookIds.distinct().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }

    suspend fun setBookCollectionsMembership(
        uid: String,
        bookId: String,
        selectedCollectionIds: Set<String>,
        allCollections: List<BookCollection>,
    ): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        val batch = db.batch()
        var changes = 0

        for (col in allCollections) {
            val currentlyIn = bookId in col.bookIds
            val shouldBeIn = col.id in selectedCollectionIds
            if (currentlyIn != shouldBeIn) {
                val updatedIds = if (shouldBeIn) {
                    (col.bookIds + bookId).distinct().take(200)
                } else {
                    col.bookIds.filterNot { it == bookId }
                }
                batch.update(
                    userDoc(uid).collection("collections").document(col.id),
                    mapOf(
                        "bookIds" to updatedIds,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                changes++
            }
        }

        if (changes > 0) {
            batch.commit().await()
        }
        Unit
    }

    suspend fun renameCollection(uid: String, collectionId: String, newName: String): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        val trimmed = newName.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= 100) {
            "Collection name must be between 1 and 100 characters."
        }
        val existing = userDoc(uid).collection("collections").get().await()
            .toObjects(BookCollection::class.java)
        require(existing.none { it.id != collectionId && it.name.equals(trimmed, ignoreCase = true) }) {
            "Another collection named \"$trimmed\" already exists."
        }
        userDoc(uid).collection("collections").document(collectionId).update(
            mapOf(
                "name" to trimmed,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }

    suspend fun updateCollectionBooks(uid: String, collectionId: String, bookIds: List<String>): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        val cleanIds = bookIds.distinct().take(200)
        userDoc(uid).collection("collections").document(collectionId).update(
            mapOf(
                "bookIds" to cleanIds,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }

    suspend fun deleteCollection(uid: String, collectionId: String): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        userDoc(uid).collection("collections").document(collectionId).delete().await()
        Unit
    }

    suspend fun submitOrUpdateReview(
        uid: String,
        userName: String,
        bookId: String,
        rating: Long,
        comment: String,
    ): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        val cleanRating = rating.coerceIn(0L, 5L)
        val cleanComment = comment.trim().take(2000)
        val safeName = userName.trim().ifBlank { "Reader" }.take(120)
        require(cleanRating >= 1L || cleanComment.isNotEmpty()) {
            "Please select a star rating or write a comment."
        }

        val reviewId = "${bookId}_$uid"
        val reviewRef = db.collection("reviews").document(reviewId)
        val bookRef = db.collection("books").document(bookId)

        db.runTransaction { tx ->
            val reviewSnap = tx.get(reviewRef)
            val bookSnap = tx.get(bookRef)
            val existed = reviewSnap.exists()
            val oldRating = if (existed) (reviewSnap.getLong("rating") ?: 0L) else 0L

            if (!existed) {
                tx.set(
                    reviewRef,
                    mapOf(
                        "bookId" to bookId,
                        "userId" to uid,
                        "userName" to safeName,
                        "rating" to cleanRating,
                        "comment" to cleanComment,
                        "isVisible" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                tx.update(
                    reviewRef,
                    mapOf(
                        "userName" to safeName,
                        "rating" to cleanRating,
                        "comment" to cleanComment,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            if (bookSnap.exists() && bookSnap.getString("status") == BookStatus.APPROVED.value) {
                val oldSum = bookSnap.getLong("ratingSum") ?: 0L
                val oldCount = bookSnap.getLong("ratingCount") ?: 0L
                val oldWasRated = if (existed && oldRating > 0L) 1L else 0L
                val newIsRated = if (cleanRating > 0L) 1L else 0L
                val newSum = (oldSum - oldRating + cleanRating).coerceAtLeast(0L)
                val newCount = (oldCount - oldWasRated + newIsRated).coerceAtLeast(0L)

                tx.update(
                    bookRef,
                    mapOf(
                        "ratingSum" to newSum,
                        "ratingCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            null
        }.await()
        Unit
    }

    suspend fun deleteMyReview(uid: String, review: Review): Result<Unit> = runCatchingExceptCancel {
        requireReaderUid(uid)
        require(review.userId == uid) { "You can only delete your own review." }
        val reviewRef = db.collection("reviews").document(review.id)
        val bookRef = db.collection("books").document(review.bookId)

        db.runTransaction { tx ->
            val reviewSnap = tx.get(reviewRef)
            val bookSnap = tx.get(bookRef)
            if (!reviewSnap.exists()) return@runTransaction null
            val oldRating = reviewSnap.getLong("rating") ?: 0L

            tx.delete(reviewRef)

            if (bookSnap.exists() &&
                bookSnap.getString("status") == BookStatus.APPROVED.value &&
                oldRating > 0L
            ) {
                val oldSum = bookSnap.getLong("ratingSum") ?: 0L
                val oldCount = bookSnap.getLong("ratingCount") ?: 0L
                tx.update(
                    bookRef,
                    mapOf(
                        "ratingSum" to (oldSum - oldRating).coerceAtLeast(0L),
                        "ratingCount" to (oldCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            null
        }.await()
        Unit
    }

    private fun bookToCartOrWishlistMap(book: Book): Map<String, Any> = mapOf(
        "bookId" to book.id,
        "publisherId" to book.publisherId.take(128).ifBlank { "publisher" },
        "title" to book.title.trim().take(255).ifBlank { "Book" },
        "authorsText" to book.authorsDisplay.trim().take(300),
        "publisherName" to book.publisherName.trim().take(200).ifBlank { "Publisher" },
        "price" to book.price.coerceIn(0.0, 10000.0),
        "coverUrl" to book.coverUrl.take(1500),
        "fileFormat" to BookFileFormat.fromValue(book.fileFormat).value,
        "addedAt" to FieldValue.serverTimestamp(),
    )

    private suspend inline fun <T> runCatchingExceptCancel(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}