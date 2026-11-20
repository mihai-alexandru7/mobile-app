package com.florilegia.data.repository

import com.florilegia.data.model.Book
import com.florilegia.data.model.BookStatus
import com.florilegia.data.model.CategoryItem
import com.florilegia.data.model.GenreItem
import com.florilegia.data.model.LanguageItem
import com.florilegia.data.model.Review
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class CatalogRepository(
    private val db: FirebaseFirestore,
) {
    fun observeApprovedBooksResult(): Flow<Result<List<Book>>> =
        db.collection("books")
            .whereEqualTo("status", BookStatus.APPROVED.value)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                Result.success(list)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(Result.failure(error))
            }

    fun observeBookResult(bookId: String): Flow<Result<Book?>> =
        db.collection("books")
            .document(bookId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) Result.success(null)
                else Result.success(snap.toObject(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(Result.failure(error))
            }

    fun observeVisibleReviews(bookId: String): Flow<List<Review>> =
        db.collection("reviews")
            .whereEqualTo("bookId", bookId)
            .whereEqualTo("isVisible", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeActiveGenres(): Flow<List<GenreItem>> =
        db.collection("genres")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(GenreItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeActiveCategories(): Flow<List<CategoryItem>> =
        db.collection("categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeActiveLanguages(): Flow<List<LanguageItem>> =
        db.collection("languages")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(LanguageItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
}