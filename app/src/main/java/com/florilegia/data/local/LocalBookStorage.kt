package com.florilegia.data.local

import android.content.Context
import com.florilegia.data.model.BookFileFormat
import java.io.File

class LocalBookStorage(context: Context) {
    private val libraryRootDir = File(context.applicationContext.filesDir, "library")

    fun getBookFile(bookId: String, formatRaw: String): File {
        val format = BookFileFormat.fromValue(formatRaw)
        return File(File(libraryRootDir, bookId), "book.${format.value}")
    }

    fun isBookDownloaded(bookId: String, formatRaw: String): Boolean {
        val file = getBookFile(bookId, formatRaw)
        return file.exists() && file.length() > 0L
    }

    fun getDownloadedSizeBytes(bookId: String, formatRaw: String): Long {
        val file = getBookFile(bookId, formatRaw)
        return if (file.exists()) file.length() else 0L
    }

    fun deleteLocalBook(bookId: String): Boolean {
        val bookDir = File(libraryRootDir, bookId)
        return if (bookDir.exists()) bookDir.deleteRecursively() else true
    }

    fun getAllDownloadedBookIds(): Set<String> {
        if (!libraryRootDir.exists()) return emptySet()
        return libraryRootDir.listFiles()
            ?.asSequence()
            ?.filter { it.isDirectory }
            ?.filter { dir ->
                BookFileFormat.entries.any { fmt ->
                    val f = File(dir, "book.${fmt.value}")
                    f.exists() && f.length() > 0L
                }
            }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()
    }

    fun getTotalOfflineStorageBytes(): Long {
        if (!libraryRootDir.exists()) return 0L
        return libraryRootDir.walkTopDown()
            .filter { it.isFile && !it.name.endsWith(".part") }
            .sumOf { it.length() }
    }
}