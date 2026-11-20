package com.florilegia.domain

import com.florilegia.data.model.Book
import com.florilegia.data.model.authorsDisplay
import com.florilegia.data.model.averageRating

enum class BookSortOption(val label: String) {
    NEWEST("Newest"),
    PRICE_LOW_HIGH("Price: Low → High"),
    PRICE_HIGH_LOW("Price: High → Low"),
    TITLE_AZ("Title: A–Z"),
    TOP_RATED("Top Rated"),
}

data class CatalogFilterState(
    val query: String = "",
    val genreId: String? = null,
    val categoryId: String? = null,
    val languageId: String? = null,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val sortOption: BookSortOption = BookSortOption.NEWEST,
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            genreId,
            categoryId,
            languageId,
            minPrice,
            maxPrice,
        ).size + if (sortOption != BookSortOption.NEWEST) 1 else 0

    val hasActiveSearchOrFilters: Boolean
        get() = query.isNotBlank() || activeFilterCount > 0
}

object CatalogFilterEngine {

    fun apply(books: List<Book>, filter: CatalogFilterState): List<Book> {
        val q = filter.query.trim().lowercase()

        val matching = books.filter { book ->
            val matchesQuery = q.isBlank() ||
                    book.title.lowercase().contains(q) ||
                    book.authorsDisplay.lowercase().contains(q) ||
                    book.publisherName.lowercase().contains(q) ||
                    book.isbn.orEmpty().lowercase().contains(q)

            val matchesGenre = filter.genreId == null || filter.genreId in book.genreIds
            val matchesCategory = filter.categoryId == null || filter.categoryId in book.categoryIds
            val matchesLanguage = filter.languageId == null || book.languageId == filter.languageId
            val matchesMinPrice = filter.minPrice == null || book.price >= filter.minPrice
            val matchesMaxPrice = filter.maxPrice == null || book.price <= filter.maxPrice

            matchesQuery &&
                    matchesGenre &&
                    matchesCategory &&
                    matchesLanguage &&
                    matchesMinPrice &&
                    matchesMaxPrice
        }

        return when (filter.sortOption) {
            BookSortOption.NEWEST ->
                matching.sortedByDescending { it.createdAt?.seconds ?: 0L }
            BookSortOption.PRICE_LOW_HIGH ->
                matching.sortedWith(compareBy<Book> { it.price }.thenBy { it.title.lowercase() })
            BookSortOption.PRICE_HIGH_LOW ->
                matching.sortedWith(compareByDescending<Book> { it.price }.thenBy { it.title.lowercase() })
            BookSortOption.TITLE_AZ ->
                matching.sortedBy { it.title.lowercase() }
            BookSortOption.TOP_RATED ->
                matching.sortedWith(
                    compareByDescending<Book> { it.averageRating }
                        .thenByDescending { it.ratingCount }
                        .thenByDescending { it.salesCount }
                        .thenBy { it.title.lowercase() }
                )
        }
    }

    fun newReleases(books: List<Book>, limit: Int = 8): List<Book> =
        books.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(limit)

    fun topPicks(books: List<Book>, limit: Int = 8): List<Book> {
        val ratedOrFeatured = books.sortedWith(
            compareByDescending<Book> { it.averageRating }
                .thenByDescending { it.ratingCount }
                .thenByDescending { it.salesCount }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
        return ratedOrFeatured.take(limit)
    }

    fun bestSellers(books: List<Book>, limit: Int = 8): List<Book> =
        books.filter { it.salesCount > 0L }
            .sortedWith(
                compareByDescending<Book> { it.salesCount }
                    .thenByDescending { it.averageRating }
                    .thenBy { it.title.lowercase() }
            )
            .take(limit)
}