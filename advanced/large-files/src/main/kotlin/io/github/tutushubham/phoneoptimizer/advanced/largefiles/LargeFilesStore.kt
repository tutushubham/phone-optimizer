package io.github.tutushubham.phoneoptimizer.advanced.largefiles

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.tutushubham.scan.DeleteVerdict
import io.github.tutushubham.scan.FileTreeScanner
import io.github.tutushubham.scan.PathPolicy
import io.github.tutushubham.scan.ScanEvent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.nio.file.Files

private const val STORAGE_DOCUMENTS = "com.android.externalstorage.documents"

/** Where a list comes from: one filter chip each. */
internal enum class Source { Media, Folder, Downloads }

/**
 * One listed file. [key] is what a removal is asked for: the MediaStore uri, the document uri or the path.
 * [folder] is what the row shows. [uri] is null for a file found by path.
 */
internal data class LargeFile(
    val key: String,
    val name: String,
    val folder: String,
    val bytes: Long,
    val modifiedMillis: Long,
    val uri: Uri? = null,
)

internal data class Listing(
    val files: List<LargeFile>,
    val unreadable: Int = 0,
)

/** A folder the user picked in the system picker. */
internal data class Folder(
    val tree: Uri,
    val path: String,
)

internal class AccessLost : Exception()

/** Lists and deletes files found by path or in a picked folder. Photos and videos go through `media` instead. */
internal class LargeFilesStore(
    private val ownPackage: String,
    private val shared: String,
    private val allFiles: () -> Boolean,
    private val resolver: ContentResolver,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    /** A file the user may pick to delete: theirs, in storage, media included. Never app data, never a root. */
    fun mayDelete(path: String): Boolean {
        val volume = if (path == shared || path.startsWith("$shared/")) shared else path.split('/').take(VOLUME_PARTS).joinToString("/")
        val verdict = PathPolicy(ownPackage, listOf(volume)).canDelete(path)
        return verdict == DeleteVerdict.Allowed || verdict == DeleteVerdict.UserMedia
    }

    // Android's own names for what is in the system trash or still being written: not the user's to delete here.
    private fun LargeFile.inTrashOrUnfinished() = name.startsWith(".trashed-") || name.startsWith(".pending-")

    /** Everything in shared storage but the Android folder, which holds what belongs to apps. */
    suspend fun downloads(minBytes: Long): Listing =
        withContext(io) {
            val top = File(shared).listFiles()
            // Without the access Android lists folders as empty, so the access is checked after listing.
            requireAccess()
            if (top == null) return@withContext Listing(emptyList(), unreadable = 1)
            val (folders, files) =
                top
                    .filterNot { Files.isSymbolicLink(it.toPath()) || it.name.equals("Android", ignoreCase = true) }
                    .partition { it.isDirectory }
            val found = files.filter { it.length() >= minBytes }.map { entry(it.path, it.length(), it.lastModified()) }.toMutableList()
            var unreadable = 0
            FileTreeScanner(folders, io) { it.length() >= minBytes }.scan().collect { event ->
                if (event is ScanEvent.Finished) {
                    found += event.files.map { entry(it.path, it.sizeBytes, it.lastModifiedMillis) }
                    unreadable = event.unreadable.size
                }
            }
            requireAccess()
            Listing(found.filter { mayDelete(it.key) && !it.inTrashOrUnfinished() }.sortedByDescending { it.bytes }, unreadable)
        }

    private fun requireAccess() {
        if (!allFiles()) throw AccessLost()
    }

    private fun entry(
        path: String,
        bytes: Long,
        modified: Long,
    ): LargeFile {
        val file = File(path)
        val key = file.invariantSeparatorsPath
        val folder =
            file.parentFile
                ?.invariantSeparatorsPath
                .orEmpty()
                .removePrefix(shared)
                .trim('/')
        return LargeFile(key, file.name, "$folder/", bytes, modified)
    }

    /** Null for a folder that is not on this phone's storage or its card: it has no path to show or judge. */
    fun folder(tree: Uri): Folder? {
        if (tree.authority != STORAGE_DOCUMENTS || !DocumentsContract.isTreeUri(tree)) return null
        val path = pathOf(DocumentsContract.getTreeDocumentId(tree)) ?: return null
        return Folder(tree, path)
    }

    private fun pathOf(documentId: String): String? {
        val volume = documentId.substringBefore(':', "")
        val root =
            when {
                volume == "primary" -> shared
                CARD.matches(volume) -> "/storage/$volume"
                else -> return null
            }
        return "$root/${documentId.substringAfter(':')}".trimEnd('/')
    }

    suspend fun inFolder(
        folder: Folder,
        minBytes: Long,
    ): Listing =
        withContext(io) {
            val found = mutableListOf<LargeFile>()
            var unreadable = 0
            val stack = ArrayDeque(listOf(DocumentsContract.getTreeDocumentId(folder.tree)))
            while (stack.isNotEmpty()) {
                val parent = stack.removeLast()
                val children = documents(DocumentsContract.buildChildDocumentsUriUsingTree(folder.tree, parent))
                if (children == null) {
                    unreadable++
                    continue
                }
                for (child in children) {
                    currentCoroutineContext().ensureActive()
                    if (child.folder) {
                        stack += child.id
                        continue
                    }
                    val path = pathOf(child.id) ?: continue
                    if (child.size < minBytes || !mayDelete(path)) continue
                    val uri = DocumentsContract.buildDocumentUriUsingTree(folder.tree, child.id)
                    val name = path.substringAfterLast('/')
                    val file = LargeFile(uri.toString(), name, path.removeSuffix(name), child.size, child.modified, uri)
                    if (!file.inTrashOrUnfinished()) found += file
                }
            }
            Listing(found.sortedByDescending { it.bytes }, unreadable)
        }

    /** False when a listed file is gone. MediaStore tells its own changes, so media is not asked about. */
    fun exists(file: LargeFile): Boolean =
        try {
            if (file.uri == null) File(file.key).isFile else !documents(file.uri).isNullOrEmpty()
        } catch (_: FileNotFoundException) {
            false
        } catch (_: RuntimeException) {
            // A provider that cannot answer is not a file that is gone.
            true
        }

    /** Deletes one file if it is still what was listed. True means it is deleted. */
    fun delete(file: LargeFile): Boolean =
        try {
            if (file.uri == null) deleteFile(file) else deleteDocument(file, file.uri)
        } catch (_: SecurityException) {
            false
        } catch (_: FileNotFoundException) {
            false
        } catch (_: RuntimeException) {
            // A documents provider passes its own errors on.
            false
        }

    private fun deleteFile(listed: LargeFile): Boolean {
        val file = File(listed.key)
        return allFiles() &&
            mayDelete(listed.key) &&
            !linkOnTheWay(file) &&
            file.isFile &&
            file.length() == listed.bytes &&
            file.lastModified() == listed.modifiedMillis &&
            file.delete()
    }

    // A link anywhere below shared storage would delete something that was not judged.
    private fun linkOnTheWay(file: File): Boolean =
        !file.invariantSeparatorsPath.startsWith("$shared/") ||
            generateSequence(file) { it.parentFile }
                .takeWhile { it.invariantSeparatorsPath != shared }
                .any { Files.isSymbolicLink(it.toPath()) }

    private fun deleteDocument(
        listed: LargeFile,
        uri: Uri,
    ): Boolean {
        val path = pathOf(DocumentsContract.getDocumentId(uri))
        val now = documents(uri)?.singleOrNull()
        return path != null &&
            mayDelete(path) &&
            now != null &&
            !now.folder &&
            now.size == listed.bytes &&
            now.modified == listed.modifiedMillis &&
            DocumentsContract.deleteDocument(resolver, uri)
    }

    private class Doc(
        val id: String,
        val folder: Boolean,
        val size: Long,
        val modified: Long,
    )

    private fun documents(uri: Uri): List<Doc>? {
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED)
        return resolver.query(uri, columns, null, null, null)?.use {
            buildList {
                while (it.moveToNext()) {
                    add(Doc(it.getString(0), it.getString(1) == Document.MIME_TYPE_DIR, it.getLong(2), it.getLong(3)))
                }
            }
        }
    }

    private companion object {
        /** `/storage/1234-ABCD`: the empty first part and two names. */
        const val VOLUME_PARTS = 3
        val CARD = Regex("[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}")
    }
}

internal fun largeFilesStore(
    context: Context,
    allFiles: () -> Boolean,
): LargeFilesStore =
    LargeFilesStore(
        context.packageName,
        Environment.getExternalStorageDirectory().invariantSeparatorsPath,
        allFiles,
        context.contentResolver,
    )
