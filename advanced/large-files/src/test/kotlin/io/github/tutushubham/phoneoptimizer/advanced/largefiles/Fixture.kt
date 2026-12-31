package io.github.tutushubham.phoneoptimizer.advanced.largefiles

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.safety.HistoryStore
import kotlinx.coroutines.flow.MutableStateFlow
import org.robolectric.Robolectric

internal class FakeHistory : HistoryStore {
    override val entries = MutableStateFlow<List<HistoryEntry>>(emptyList())

    override suspend fun add(entry: HistoryEntry) {
        entries.value = listOf(entry) + entries.value
    }

    override suspend fun clear() = Unit
}

/** The system's documents provider over [files]: document id to size, a null size for a folder. */
internal class FakeDocuments : ContentProvider() {
    val files = linkedMapOf<String, Long?>()
    val deleted = mutableListOf<String>()

    /** Thrown by every query while set. */
    var error: RuntimeException? = null

    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor {
        error?.let { throw it }
        val id = DocumentsContract.getDocumentId(uri)
        val children = uri.lastPathSegment == "children"
        val found = files.filterKeys { if (children) it.startsWith("$id/") && '/' !in it.removePrefix("$id/") else it == id }
        return MatrixCursor(projection!!).apply {
            found.forEach { (document, size) ->
                addRow(arrayOf<Any?>(document, if (size == null) Document.MIME_TYPE_DIR else "application/octet-stream", size ?: 0L, 5L))
            }
        }
    }

    override fun call(
        method: String,
        arg: String?,
        extras: Bundle?,
    ): Bundle {
        check(method == "android:deleteDocument") { method }
        @Suppress("DEPRECATION")
        val id = DocumentsContract.getDocumentId(extras!!.getParcelable("uri")!!)
        deleted += id
        files.remove(id)
        return Bundle()
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<String>?,
    ) = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?,
    ) = 0

    companion object {
        const val AUTHORITY = "com.android.externalstorage.documents"

        fun install(): FakeDocuments = Robolectric.buildContentProvider(FakeDocuments::class.java).create(AUTHORITY).get()

        fun tree(
            id: String,
            authority: String = AUTHORITY,
        ): Uri = DocumentsContract.buildTreeDocumentUri(authority, id)
    }
}
