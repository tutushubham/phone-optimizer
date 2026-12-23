package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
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

private const val CHECK_EVERY = 100
private const val STORAGE_DOCUMENTS = "com.android.externalstorage.documents"
private const val PRIMARY = "primary:"

/** Something that matched. [key] is what [JunkRules] judges; [document] is the handle when it came from a picked folder. */
internal data class Finding(
    val key: String,
    val category: Category,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val document: Uri? = null,
)

internal sealed interface ScanScope {
    data object AllFiles : ScanScope

    data object OwnCache : ScanScope

    data class Folder(
        val tree: Uri,
        val path: String,
    ) : ScanScope
}

internal enum class DeleteFailure { Protected, AccessOff, Changed, Gone, Failed }

/** What a scan has so far; read it after the scan ended or was cancelled. */
internal class ScanRun(
    private val onProgress: (checked: Int, found: Int) -> Unit = { _, _ -> },
) {
    val findings = mutableListOf<Finding>()
    val unreadable = mutableListOf<String>()
    var accessLost = false
    var checked = 0
        private set

    fun checked() {
        if (++checked % CHECK_EVERY == 0) onProgress(checked, findings.size)
    }
}

private class AccessLost : Exception()

/** Finds and deletes. It never deletes a folder that holds something, and [delete] checks everything again first. */
internal class JunkStorage(
    private val rules: JunkRules,
    private val allFiles: () -> Boolean,
    private val resolver: ContentResolver,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Free space of the volume that holds shared storage and this app's cache; null when it cannot be read. */
    val freeBytes: () -> Long?,
) {
    /** The [ScanScope] for a picked folder, or null for one that is not in this phone's shared storage or is protected. */
    fun folder(tree: Uri): ScanScope.Folder? {
        if (tree.authority != STORAGE_DOCUMENTS || !DocumentsContract.isTreeUri(tree)) return null
        val path = pathOf(DocumentsContract.getTreeDocumentId(tree)) ?: return null
        return ScanScope.Folder(tree, path).takeIf { rules.isSearched(path) }
    }

    suspend fun scan(
        scope: ScanScope,
        run: ScanRun,
    ) = withContext(io) {
        walk(rules.ownCaches.map(::File).filter { it.isDirectory }, run) {}
        try {
            when (scope) {
                ScanScope.AllFiles -> scanShared(run)
                is ScanScope.Folder -> scanDocuments(scope, run)
                ScanScope.OwnCache -> Unit
            }
        } catch (_: AccessLost) {
            run.accessLost = true
        }
    }

    // Without the access Android lists folders as empty, so no listing counts until the access is confirmed after it.
    private fun requireAccess() {
        if (!allFiles()) throw AccessLost()
    }

    private suspend fun scanShared(run: ScanRun) {
        val root = File(rules.sharedRoot)
        val top = root.listFiles()
        requireAccess()
        if (top == null) {
            run.unreadable += rules.sharedRoot
            return
        }
        val (folders, files) = top.filterNot { Files.isSymbolicLink(it.toPath()) }.partition { it.isDirectory }
        files.forEach { check(it, run) }
        val searched = folders.filter { rules.isSearched(it.invariantSeparatorsPath) }
        walk(searched, run) { requireAccess() }
        findEmptyFolders(searched, run)
        requireAccess()
    }

    private suspend fun walk(
        roots: List<File>,
        run: ScanRun,
        guard: () -> Unit,
    ) {
        // The run keeps the matches, so a cancelled scan still has them.
        FileTreeScanner(roots, io) { file ->
            check(file, run)
            if (run.checked % CHECK_EVERY == 0) guard()
            false
        }.scan().collect { if (it is ScanEvent.Finished) run.unreadable += it.unreadable }
    }

    private fun check(
        file: File,
        run: ScanRun,
    ) {
        val key = file.invariantSeparatorsPath
        rules.categoryOf(key)?.let { run.findings += Finding(key, it, file.length(), file.lastModified()) }
        run.checked()
    }

    // FileTreeScanner reports files only.
    private suspend fun findEmptyFolders(
        roots: List<File>,
        run: ScanRun,
    ) {
        val stack = ArrayDeque(roots)
        while (stack.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            val folder = stack.removeLast()
            val entries = folder.listFiles() ?: continue
            if (entries.isEmpty()) {
                requireAccess()
                val key = folder.invariantSeparatorsPath + "/"
                rules.categoryOf(key)?.let { run.findings += Finding(key, it, 0, folder.lastModified()) }
            } else {
                stack += entries.filter { it.isDirectory && !Files.isSymbolicLink(it.toPath()) }
            }
        }
    }

    // Files only: Android deletes a document folder with everything in it, so an empty one cannot be deleted safely.
    private suspend fun scanDocuments(
        scope: ScanScope.Folder,
        run: ScanRun,
    ) {
        val stack = ArrayDeque(listOf(DocumentsContract.getTreeDocumentId(scope.tree)))
        while (stack.isNotEmpty()) {
            val folder = stack.removeLast()
            val children = documents(DocumentsContract.buildChildDocumentsUriUsingTree(scope.tree, folder))
            if (children == null) {
                run.unreadable += pathOf(folder) ?: folder
                continue
            }
            for (child in children) {
                currentCoroutineContext().ensureActive()
                val path = pathOf(child.id) ?: continue
                if (child.folder) {
                    if (rules.isSearched(path)) stack += child.id
                    continue
                }
                rules.categoryOf(path)?.let {
                    val uri = DocumentsContract.buildDocumentUriUsingTree(scope.tree, child.id)
                    run.findings += Finding(path, it, child.size, child.modified, uri)
                }
                run.checked()
            }
        }
    }

    /** Deletes one finding if it is still what the scan saw. Null means it is deleted. */
    fun delete(finding: Finding): DeleteFailure? =
        try {
            when {
                rules.categoryOf(finding.key) != finding.category -> DeleteFailure.Protected
                finding.document != null -> deleteDocument(finding, finding.document)
                else -> deleteFile(finding)
            }
        } catch (_: SecurityException) {
            DeleteFailure.AccessOff
        } catch (_: FileNotFoundException) {
            DeleteFailure.Gone
        } catch (_: RuntimeException) {
            // A documents provider passes its own errors on.
            DeleteFailure.Failed
        }

    private fun deleteFile(finding: Finding): DeleteFailure? {
        if (finding.category != Category.OwnCache && !allFiles()) return DeleteFailure.AccessOff
        val file = File(finding.key)
        return when {
            // A link anywhere on the way would delete something the rules did not judge.
            linkOnTheWay(file) -> DeleteFailure.Protected

            !file.exists() -> DeleteFailure.Gone

            finding.key.endsWith("/") -> deleteEmptyFolder(file)

            !file.isFile || file.length() != finding.sizeBytes || file.lastModified() != finding.modifiedMillis -> DeleteFailure.Changed

            else -> DeleteFailure.Failed.takeUnless { file.delete() }
        }
    }

    // File.delete refuses a folder that holds anything, also something added after this check.
    private fun deleteEmptyFolder(folder: File): DeleteFailure? =
        when {
            !folder.isDirectory || folder.list()?.isEmpty() != true -> DeleteFailure.Changed
            else -> DeleteFailure.Failed.takeUnless { folder.delete() }
        }

    private fun linkOnTheWay(file: File): Boolean {
        val key = file.invariantSeparatorsPath
        val root = (rules.ownCaches + rules.sharedRoot).firstOrNull { key.startsWith("$it/") } ?: return true
        return generateSequence(file) { it.parentFile }
            .takeWhile { it.invariantSeparatorsPath != root }
            .any { Files.isSymbolicLink(it.toPath()) }
    }

    private fun deleteDocument(
        finding: Finding,
        uri: Uri,
    ): DeleteFailure? {
        if (pathOf(DocumentsContract.getDocumentId(uri)) != finding.key) return DeleteFailure.Protected
        val now = documents(uri)?.singleOrNull() ?: return DeleteFailure.Gone
        if (now.folder || now.size != finding.sizeBytes || now.modified != finding.modifiedMillis) return DeleteFailure.Changed
        return DeleteFailure.Failed.takeUnless { DocumentsContract.deleteDocument(resolver, uri) }
    }

    private class Doc(
        val id: String,
        val folder: Boolean,
        val size: Long,
        val modified: Long,
    )

    private fun documents(uri: Uri): List<Doc>? {
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED)
        val cursor =
            try {
                resolver.query(uri, columns, null, null, null)
            } catch (_: RuntimeException) {
                null
            }
        return cursor?.use {
            buildList {
                while (it.moveToNext()) {
                    add(Doc(it.getString(0), it.getString(1) == Document.MIME_TYPE_DIR, it.getLong(2), it.getLong(3)))
                }
            }
        }
    }

    // Only the phone's own shared storage: a card or a cloud folder has no path the rules can judge.
    private fun pathOf(documentId: String): String? =
        documentId.takeIf { it.startsWith(PRIMARY) }?.let { "${rules.sharedRoot}/${it.removePrefix(PRIMARY)}".trimEnd('/') }
}

/** The rules for this phone. */
internal fun junkRules(context: Context): JunkRules {
    val shared = Environment.getExternalStorageDirectory().invariantSeparatorsPath
    return JunkRules(
        policy = PathPolicy(context.packageName, listOf(shared)),
        sharedRoot = shared,
        ownCaches = listOfNotNull(context.cacheDir, context.externalCacheDir).map { it.invariantSeparatorsPath },
    )
}

internal fun junkStorage(
    context: Context,
    rules: JunkRules,
    allFiles: () -> Boolean,
): JunkStorage =
    JunkStorage(
        rules = rules,
        allFiles = allFiles,
        resolver = context.contentResolver,
        freeBytes = {
            try {
                StatFs(rules.sharedRoot).availableBytes
            } catch (_: IllegalArgumentException) {
                null
            }
        },
    )
