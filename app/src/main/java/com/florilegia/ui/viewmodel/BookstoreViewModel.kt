package com.florilegia.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.florilegia.data.model.Book
import com.florilegia.data.model.CategoryItem
import com.florilegia.data.model.GenreItem
import com.florilegia.data.model.LanguageItem
import com.florilegia.data.model.Review
import com.florilegia.data.repository.CatalogRepository
import com.florilegia.domain.BookSortOption
import com.florilegia.domain.CatalogFilterEngine
import com.florilegia.domain.CatalogFilterState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class BookstoreUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allBooks: List<Book> = emptyList(),
    val filteredBooks: List<Book> = emptyList(),
    val newReleases: List<Book> = emptyList(),
    val topPicks: List<Book> = emptyList(),
    val bestSellers: List<Book> = emptyList(),
    val genres: List<GenreItem> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val languages: List<LanguageItem> = emptyList(),
    val filter: CatalogFilterState = CatalogFilterState(),
)

data class BookDetailUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val book: Book? = null,
    val reviews: List<Review> = emptyList(),
    val genreNames: List<String> = emptyList(),
    val categoryNames: List<String> = emptyList(),
)

class BookstoreViewModel(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val _filterState = MutableStateFlow(CatalogFilterState())

    private val approvedBooksResult = catalogRepository.observeApprovedBooksResult()
    private val genresFlow = catalogRepository.observeActiveGenres()
    private val categoriesFlow = catalogRepository.observeActiveCategories()
    private val languagesFlow = catalogRepository.observeActiveLanguages()

    val uiState: StateFlow<BookstoreUiState> = combine(
        approvedBooksResult,
        genresFlow,
        categoriesFlow,
        languagesFlow,
        _filterState,
    ) { booksRes, genres, categories, languages, filter ->
        if (booksRes.isFailure) {
            BookstoreUiState(
                isLoading = false,
                errorMessage = booksRes.exceptionOrNull()?.localizedMessage ?: "Failed to load catalog.",
                genres = genres,
                categories = categories,
                languages = languages,
                filter = filter,
            )
        } else {
            val all = booksRes.getOrDefault(emptyList())
            val filtered = CatalogFilterEngine.apply(all, filter)
            BookstoreUiState(
                isLoading = false,
                errorMessage = null,
                allBooks = all,
                filteredBooks = filtered,
                newReleases = CatalogFilterEngine.newReleases(all),
                topPicks = if (all.size >= 2 || all.any { it.ratingCount > 0L }) {
                    CatalogFilterEngine.topPicks(all)
                } else emptyList(),
                bestSellers = CatalogFilterEngine.bestSellers(all),
                genres = genres,
                categories = categories,
                languages = languages,
                filter = filter,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), BookstoreUiState())

    fun observeBookDetail(bookId: String): Flow<BookDetailUiState> = combine(
        catalogRepository.observeBookResult(bookId),
        catalogRepository.observeVisibleReviews(bookId),
        genresFlow,
        categoriesFlow,
    ) { bookRes, reviews, genres, categories ->
        if (bookRes.isFailure) {
            BookDetailUiState(
                isLoading = false,
                errorMessage = bookRes.exceptionOrNull()?.localizedMessage ?: "Could not load book details.",
            )
        } else {
            val book = bookRes.getOrNull()
            val genreNames = book?.genreIds?.mapNotNull { gid ->
                genres.firstOrNull { it.id == gid }?.name
            }.orEmpty()
            val categoryNames = book?.categoryIds?.mapNotNull { cid ->
                categories.firstOrNull { it.id == cid }?.name
            }.orEmpty()

            BookDetailUiState(
                isLoading = false,
                book = book,
                reviews = reviews,
                genreNames = genreNames,
                categoryNames = categoryNames,
            )
        }
    }

    fun updateQuery(query: String) {
        _filterState.value = _filterState.value.copy(query = query)
    }

    fun applyFilters(
        genreId: String?,
        categoryId: String?,
        languageId: String?,
        minPrice: Double?,
        maxPrice: Double?,
        sortOption: BookSortOption,
    ) {
        _filterState.value = _filterState.value.copy(
            genreId = genreId,
            categoryId = categoryId,
            languageId = languageId,
            minPrice = minPrice,
            maxPrice = maxPrice,
            sortOption = sortOption,
        )
    }

    fun clearGenreFilter() {
        _filterState.value = _filterState.value.copy(genreId = null)
    }

    fun clearCategoryFilter() {
        _filterState.value = _filterState.value.copy(categoryId = null)
    }

    fun clearLanguageFilter() {
        _filterState.value = _filterState.value.copy(languageId = null)
    }

    fun clearPriceFilter() {
        _filterState.value = _filterState.value.copy(minPrice = null, maxPrice = null)
    }

    fun resetFilters() {
        _filterState.value = CatalogFilterState(query = _filterState.value.query)
    }

    fun resetAll() {
        _filterState.value = CatalogFilterState()
    }
}