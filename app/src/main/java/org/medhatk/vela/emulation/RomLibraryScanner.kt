package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import com.swordfish.libretrodroid.VirtualFile
import org.medhatk.vela.domain.EmulatedGame
import java.security.MessageDigest

private const val TAG = "RomLibraryScanner"
private const val MAX_SCAN_DEPTH = 2

internal data class SafRomEntry(
    val displayName: String,
    val contentUri: String,
    val parentDocId: String = "",
)

/**
 * Discovers playable ROM files from SAF folders/documents and opens [VirtualFile] descriptors
 * (including `.cue` sibling tracks) for LibretroDroid without copying huge disc images.
 */
class RomLibraryScanner(private val context: Context) {

    fun scanFolder(systemId: EmulatedSystemId, folderUriString: String): List<EmulatedGame> {
        val spec = EmulatorCoreRegistry.bySystem(systemId)
        val entries = listSafChildren(folderUriString)
        val playable = filterPlayableEntries(spec, entries)
        val now = System.currentTimeMillis()
        return playable.map { entry ->
            EmulatedGame(
                id = stableGameId(systemId, entry.contentUri),
                systemId = systemId,
                title = EmulatorCoreRegistry.cleanRomTitle(entry.displayName),
                contentUri = entry.contentUri,
                fileName = entry.displayName,
                folderUri = folderUriString,
                addedAtMillis = now,
            )
        }
    }

    fun buildSingleGame(systemId: EmulatedSystemId, documentUri: Uri): EmulatedGame? {
        val spec = EmulatorCoreRegistry.bySystem(systemId)
        val name = queryDisplayName(documentUri)?.takeIf { EmulatorCoreRegistry.isSupportedFor(spec, it) }
        return name?.let { validName ->
            val uriString = documentUri.toString()
            EmulatedGame(
                id = stableGameId(systemId, uriString),
                systemId = systemId,
                title = EmulatorCoreRegistry.cleanRomTitle(validName),
                contentUri = uriString,
                fileName = validName,
                folderUri = null,
                addedAtMillis = System.currentTimeMillis(),
            )
        }
    }

    fun openVirtualFiles(game: EmulatedGame): List<VirtualFile> {
        val mainUri = Uri.parse(game.contentUri)
        val mainPfd = context.contentResolver.openFileDescriptor(mainUri, "r") ?: return emptyList()
        val result = mutableListOf(VirtualFile(virtualPath = game.fileName, fileDescriptor = mainPfd))
        if (EmulatorCoreRegistry.extensionOf(game.fileName) == "cue" && !game.folderUri.isNullOrBlank()) {
            attachCueTracks(mainUri, game, result)
        }
        return result
    }

    private fun attachCueTracks(mainUri: Uri, game: EmulatedGame, result: MutableList<VirtualFile>) {
        val referenced = parseCueReferencedFiles(mainUri)
        if (referenced.isEmpty()) return
        val allEntries = listSafChildren(game.folderUri.orEmpty())
        val matched = resolveCueTrackEntries(game.contentUri, referenced, allEntries)
        matched.forEach { (refName, entry) ->
            val pfd = runCatching {
                context.contentResolver.openFileDescriptor(Uri.parse(entry.contentUri), "r")
            }.getOrNull()
            if (pfd != null) result.add(VirtualFile(virtualPath = refName, fileDescriptor = pfd))
        }
    }

    private fun parseCueReferencedFiles(cueUri: Uri): List<String> = runCatching {
        context.contentResolver.openInputStream(cueUri)?.bufferedReader()?.use { reader ->
            extractCueTrackFileNames(reader.readText())
        }.orEmpty()
    }.getOrDefault(emptyList())

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun listSafChildren(folderUriString: String): List<SafRomEntry> {
        val treeUri = runCatching { Uri.parse(folderUriString) }.getOrNull()
        val treeDocId = treeUri?.let { runCatching { DocumentsContract.getTreeDocumentId(it) }.getOrNull() }
        if (treeUri == null || treeDocId == null) return emptyList()
        val items = mutableListOf<SafRomEntry>()
        collectSafChildren(treeUri, treeDocId, depth = 0, out = items)
        return items
    }

    private fun collectSafChildren(
        treeUri: Uri,
        parentDocId: String,
        depth: Int,
        out: MutableList<SafRomEntry>,
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val subDirs = mutableListOf<String>()
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idCol).orEmpty()
                    val isDir = cursor.getString(mimeCol) == DocumentsContract.Document.MIME_TYPE_DIR
                    if (isDir) {
                        if (depth < MAX_SCAN_DEPTH && docId.isNotBlank()) subDirs.add(docId)
                    } else {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(SafRomEntry(cursor.getString(nameCol).orEmpty(), docUri.toString(), parentDocId))
                    }
                }
            }
        }.onFailure { Log.w(TAG, "Failed scanning ROM folder $parentDocId", it) }
        subDirs.forEach { subDirId -> collectSafChildren(treeUri, subDirId, depth + 1, out) }
    }

    companion object {
        private val CUE_FILE_REGEX = Regex("""FILE\s+"([^"]+)"""", RegexOption.IGNORE_CASE)

        internal fun filterPlayableEntries(
            spec: EmulatorCoreSpec,
            entries: List<SafRomEntry>,
        ): List<SafRomEntry> {
            val cueFolders = entries
                .filter { EmulatorCoreRegistry.extensionOf(it.displayName) == "cue" }
                .mapTo(HashSet()) { it.parentDocId }
            return entries.filter { entry ->
                val ext = EmulatorCoreRegistry.extensionOf(entry.displayName)
                ext in spec.supportedExtensions && !(ext == "img" && entry.parentDocId in cueFolders)
            }.sortedBy { EmulatorCoreRegistry.cleanRomTitle(it.displayName).lowercase() }
        }

        internal fun resolveCueTrackEntries(
            cueContentUri: String,
            referencedNames: List<String>,
            allEntries: List<SafRomEntry>,
        ): List<Pair<String, SafRomEntry>> {
            val cueParent = allEntries.firstOrNull { it.contentUri == cueContentUri }?.parentDocId
            val sameFolder = allEntries
                .filter { cueParent != null && it.parentDocId == cueParent }
                .associateBy { it.displayName.lowercase() }
            val anyFolder = allEntries.associateBy { it.displayName.lowercase() }
            return referencedNames.mapNotNull { refName ->
                val key = refName.lowercase()
                val match = sameFolder[key] ?: anyFolder[key]
                match?.let { refName to it }
            }
        }

        internal fun extractCueTrackFileNames(cueText: String): List<String> =
            CUE_FILE_REGEX.findAll(cueText).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.toList()

        fun stableGameId(systemId: EmulatedSystemId, contentUri: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest("${systemId.code}:$contentUri".toByteArray())
            val hex = digest.take(8).joinToString("") { "%02x".format(it) }
            return "${systemId.code}_$hex"
        }
    }
}
