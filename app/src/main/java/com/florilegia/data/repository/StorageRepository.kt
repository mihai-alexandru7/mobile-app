package com.florilegia.data.repository

import android.net.Uri
import com.florilegia.data.model.BookFileFormat
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.io.File

data class UploadedCoverResult(
    val downloadUrl: String,
    val storagePath: String,
)

sealed interface DownloadProgress {
    data class Running(val bytesTransferred: Long, val totalBytes: Long) : DownloadProgress {
        val fraction: Float
            get() = if (totalBytes > 0L) {
                (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else 0f
    }

    data class Completed(val file: File) : DownloadProgress
}

class StorageRepository(
    private val storage: FirebaseStorage,
) {
    suspend fun uploadCover(
        publisherId: String,
        bookId: String,
        uri: Uri,
        mimeType: String,
        onProgress: (Float) -> Unit,
    ): Result<UploadedCoverResult> = runCatchingExceptCancel {
        val ext = when {
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            else -> "jpg"
        }
        val path = "covers/$publisherId/$bookId/cover.$ext"
        val ref = storage.reference.child(path)
        val metadata = StorageMetadata.Builder()
            .setContentType(mimeType)
            .build()

        val task = ref.putFile(uri, metadata)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0L) {
                onProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f))
            }
        }
        task.await()
        val url = ref.downloadUrl.await().toString()
        UploadedCoverResult(downloadUrl = url, storagePath = path)
    }

    suspend fun uploadBookContent(
        publisherId: String,
        bookId: String,
        uri: Uri,
        format: BookFileFormat,
        onProgress: (Float) -> Unit,
    ): Result<String> = uploadEbookFile(
        path = "books/$publisherId/$bookId/book.${format.value}",
        uri = uri,
        format = format,
        onProgress = onProgress,
    )

    suspend fun uploadBookSample(
        publisherId: String,
        bookId: String,
        uri: Uri,
        format: BookFileFormat,
        onProgress: (Float) -> Unit,
    ): Result<String> = uploadEbookFile(
        path = "samples/$publisherId/$bookId/sample.${format.value}",
        uri = uri,
        format = format,
        onProgress = onProgress,
    )

    fun downloadBookToFile(
        storagePath: String,
        destinationFile: File,
    ): Flow<DownloadProgress> = callbackFlow {
        val parentDir = destinationFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }
        val tempFile = File(parentDir, "${destinationFile.name}.part")
        if (tempFile.exists()) tempFile.delete()

        val ref = storage.reference.child(storagePath)
        val task = ref.getFile(tempFile)

        task.addOnProgressListener { snap ->
            trySend(
                DownloadProgress.Running(
                    bytesTransferred = snap.bytesTransferred,
                    totalBytes = snap.totalByteCount,
                )
            )
        }
        task.addOnSuccessListener {
            if (destinationFile.exists()) destinationFile.delete()
            if (tempFile.renameTo(destinationFile)) {
                trySend(DownloadProgress.Completed(destinationFile))
                close()
            } else {
                tempFile.delete()
                close(IllegalStateException("Could not save downloaded file to local storage."))
            }
        }
        task.addOnFailureListener { error ->
            tempFile.delete()
            close(error)
        }

        awaitClose {
            if (task.isInProgress) {
                task.cancel()
            }
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private suspend fun uploadEbookFile(
        path: String,
        uri: Uri,
        format: BookFileFormat,
        onProgress: (Float) -> Unit,
    ): Result<String> = runCatchingExceptCancel {
        val ref = storage.reference.child(path)
        val contentType = when (format) {
            BookFileFormat.EPUB -> "application/epub+zip"
            BookFileFormat.PDF -> "application/pdf"
        }
        val metadata = StorageMetadata.Builder()
            .setContentType(contentType)
            .build()

        val task = ref.putFile(uri, metadata)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0L) {
                onProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f))
            }
        }
        task.await()
        path
    }

    suspend fun deleteFileQuietly(storagePath: String?) {
        if (storagePath.isNullOrBlank()) return
        try {
            storage.reference.child(storagePath).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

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