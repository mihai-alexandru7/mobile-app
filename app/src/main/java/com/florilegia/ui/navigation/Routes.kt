package com.florilegia.ui.navigation

object Routes {
    const val BOOKSTORE = "bookstore"
    const val BOOK_DETAIL = "book/{bookId}"
    const val LIBRARY = "library"
    const val PUBLISHER = "publisher"
    const val ADMIN = "admin"
    const val ACCOUNT = "account"

    fun bookDetail(bookId: String): String = "book/$bookId"
}