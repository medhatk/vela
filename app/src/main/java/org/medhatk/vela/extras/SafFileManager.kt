package org.medhatk.vela.extras

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SafFileEntry(
    val documentId: String,
    val documentUri: String,
    val name: String,
    val mimeType: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
)

/**
 * Pure conflict-resolution and size-formatting helpers for SAF file operations.
 */
object SafConflictResolver {

    fun resolveUniqueName(desiredName: String, existingNames: Set<String>): String {
        if (desiredName !in existingNames) return desiredName
        val dotIndex = desiredName.lastIndexOf('.')
        val hasExtension = dotIndex > 0 && dotIndex < desiredName.lastIndex
        val base = if (hasExtension) desiredName.substring(0, dotIndex) else desiredName
        val ext = if (hasExtension) desiredName.substring(dotIndex) else ""

        var counter = 1
        var candidate = "$base ($counter)$ext"
        while (candidate in existingNames) {
            counter++
            candidate = "$base ($counter)$ext"
        }
        return candidate
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1_024L -> "$safe B"
            safe < 1_048_576L -> "${safe / 1_024L} KB"
            else -> "%.1f MB".format(safe / 1_048_576.0)
        }
    }
}

/**
 * Storage Access Framework (SAF) file browser supporting list, mkdir, rename,
 * conflict-safe copy with progress, and delete — without `MANAGE_EXTERNAL_STORAGE`.
 */
class SafFileRepository(
    context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun listChildren(treeUri: Uri, parentDocumentId: String): List<SafFileEntry> =
        withContext(Dispatchers.IO) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
            )
            val items = mutableListOf<SafFileEntry>()
            runCatching {
                appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                    while (cursor.moveToNext()) {
                        val docId = cursor.getString(idCol)
                        val mime = cursor.getString(mimeCol).orEmpty()
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        items.add(
                            SafFileEntry(
                                documentId = docId,
                                documentUri = docUri.toString(),
                                name = cursor.getString(nameCol).orEmpty(),
                                mimeType = mime,
                                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                                sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            ),
                        )
                    }
                }
            }
            items.sortedWith(compareByDescending<SafFileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        }

    suspend fun createFolder(treeUri: Uri, parentDocId: String, name: String): Boolean =
        withContext(Dispatchers.IO) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@withContext false
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            runCatching {
                DocumentsContract.createDocument(
                    appContext.contentResolver,
                    parentUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    trimmed,
                ) != null
            }.getOrDefault(false)
        }

    suspend fun renameEntry(entryUri: Uri, newName: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return@withContext false
        runCatching {
            DocumentsContract.renameDocument(appContext.contentResolver, entryUri, trimmed) != null
        }.getOrDefault(false)
    }

    suspend fun deleteEntry(entryUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, entryUri) }.getOrDefault(false)
    }

    suspend fun duplicateFile(
        treeUri: Uri,
        parentDocId: String,
        entry: SafFileEntry,
        existingNames: Set<String>,
        onProgress: (Float) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        if (entry.isDirectory) return@withContext false
        val uniqueName = SafConflictResolver.resolveUniqueName(entry.name, existingNames)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val targetUri = runCatching {
            DocumentsContract.createDocument(
                appContext.contentResolver,
                parentUri,
                entry.mimeType.ifBlank { "application/octet-stream" },
                uniqueName,
            )
        }.getOrNull() ?: return@withContext false

        copyStreams(Uri.parse(entry.documentUri), targetUri, entry.sizeBytes, onProgress)
    }

    private fun copyStreams(
        source: Uri,
        target: Uri,
        totalBytes: Long,
        onProgress: (Float) -> Unit,
    ): Boolean = runCatching {
        val buffer = ByteArray(COPY_BUFFER_BYTES)
        var copied = 0L
        appContext.contentResolver.openInputStream(source)?.use { input ->
            appContext.contentResolver.openOutputStream(target)?.use { output ->
                var read = input.read(buffer)
                while (read >= 0) {
                    output.write(buffer, 0, read)
                    copied += read
                    if (totalBytes > 0L) onProgress((copied.toFloat() / totalBytes).coerceIn(0f, 1f))
                    read = input.read(buffer)
                }
            }
        }
        onProgress(1f)
        true
    }.getOrDefault(false)

    private companion object {
        const val COPY_BUFFER_BYTES = 16_384
    }
}
