package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.io.File

private const val TAG = "BiosSyncManager"
private val BIOS_EXTENSIONS = setOf("bin", "rom", "bios", "img")
private const val MAX_BIOS_BYTES = 16L * 1024L * 1024L
private const val MAX_BIOS_SCAN_DEPTH = 1

data class BiosStatus(
    val syncedFileNames: List<String> = emptyList(),
    val matchedRecommended: List<String> = emptyList(),
)

/**
 * Syncs user-provided BIOS files from a SAF folder into app-private `emulation/system/`
 * where Libretro cores (`GLRetroViewData.systemDirectory`) read them directly.
 */
class BiosSyncManager(private val context: Context) {

    val systemDirectory: File
        get() = File(context.filesDir, "emulation/system").apply { mkdirs() }

    fun inspectStatus(spec: EmulatorCoreSpec): BiosStatus {
        val files = systemDirectory.listFiles()?.filter { it.isFile }?.map { it.name }?.sorted().orEmpty()
        val lowerSet = files.mapTo(HashSet()) { it.lowercase() }
        val matched = spec.recommendedBiosFiles.filter { it.lowercase() in lowerSet }
        return BiosStatus(syncedFileNames = files, matchedRecommended = matched)
    }

    fun clearSyncedBios() {
        systemDirectory.listFiles()?.forEach { file -> if (file.isFile) file.delete() }
    }

    /**
     * Extracts bundled open-source runtime assets (e.g., PPSSPP replacement fonts & compat.ini)
     * into `emulation/system/` on first launch for cores that need them.
     */
    fun ensureBundledCoreAssets(systemId: EmulatedSystemId) {
        if (systemId != EmulatedSystemId.PSP) return
        val targetRoot = File(systemDirectory, "PPSSPP")
        if (File(targetRoot, "compat.ini").isFile && File(targetRoot, "ppge_atlas.zim").isFile) return
        copyAssetTree(assetPath = "ppsspp", targetDir = targetRoot)
    }

    private fun copyAssetTree(assetPath: String, targetDir: File) {
        val children = runCatching { context.assets.list(assetPath).orEmpty() }.getOrDefault(emptyArray())
        if (children.isEmpty()) return
        targetDir.mkdirs()
        children.forEach { name ->
            val childAsset = "$assetPath/$name"
            val subChildren = runCatching { context.assets.list(childAsset).orEmpty() }.getOrDefault(emptyArray())
            if (subChildren.isNotEmpty()) {
                copyAssetTree(childAsset, File(targetDir, name))
            } else {
                val dst = File(targetDir, name)
                if (!dst.isFile || dst.length() == 0L) {
                    runCatching {
                        context.assets.open(childAsset).use { input ->
                            dst.outputStream().use { output -> input.copyTo(output) }
                        }
                    }.onFailure { Log.w(TAG, "Failed extracting asset $childAsset", it) }
                }
            }
        }
    }

    fun syncFromSafFolder(folderUriString: String?): Int {
        val treeUri = folderUriString?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val treeDocId = treeUri?.let { runCatching { DocumentsContract.getTreeDocumentId(it) }.getOrNull() }
        if (treeUri == null || treeDocId == null) return 0
        return syncSafDirectory(treeUri, treeDocId, depth = 0)
    }

    private fun syncSafDirectory(treeUri: Uri, parentDocId: String, depth: Int): Int {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        var copied = 0
        val subDirs = mutableListOf<String>()
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idCol).orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val name = cursor.getString(nameCol).orEmpty()
                    val size = cursor.getLong(sizeCol)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < MAX_BIOS_SCAN_DEPTH && docId.isNotBlank()) subDirs.add(docId)
                    } else if (isEligibleBiosFile(mime, name, size)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        if (copyIfChanged(docUri, File(systemDirectory, name), size)) copied += 1
                    }
                }
            }
        }.onFailure { Log.w(TAG, "Failed syncing BIOS folder $parentDocId", it) }
        subDirs.forEach { subDirId -> copied += syncSafDirectory(treeUri, subDirId, depth + 1) }
        return copied
    }

    private fun isEligibleBiosFile(mime: String, name: String, size: Long): Boolean {
        val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
        val ext = EmulatorCoreRegistry.extensionOf(name)
        return !isDir && ext in BIOS_EXTENSIONS && size in 1L..MAX_BIOS_BYTES
    }

    private fun copyIfChanged(srcUri: Uri, dstFile: File, expectedSize: Long): Boolean {
        if (dstFile.isFile && dstFile.length() == expectedSize) return true
        return runCatching {
            context.contentResolver.openInputStream(srcUri)?.use { input ->
                dstFile.outputStream().use { output -> input.copyTo(output) }
            }
            dstFile.isFile && dstFile.length() > 0L
        }.getOrDefault(false)
    }
}
