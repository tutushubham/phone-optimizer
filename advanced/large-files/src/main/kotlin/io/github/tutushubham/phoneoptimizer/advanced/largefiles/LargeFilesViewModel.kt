package io.github.tutushubham.phoneoptimizer.advanced.largefiles

import android.app.PendingIntent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.media.MediaAccess
import io.github.tutushubham.media.MediaFile
import io.github.tutushubham.media.MediaRemover
import io.github.tutushubham.media.MediaSource
import io.github.tutushubham.media.RemovalKind
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.safety.Confirmation
import io.github.tutushubham.safety.Preview
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import io.github.tutushubham.model.Source as MeasuredBy

internal val LARGE_FILES = FeatureId("large-files")

internal val THRESHOLDS = listOf(10_000_000L, 50_000_000L, 100_000_000L, 500_000_000L)

internal enum class Notice { Gone, OpenFailed, PickRefused }

internal data class Deletion(
    val total: Int,
    /** Moved to the system trash rather than deleted. */
    val trash: Boolean,
    val running: Boolean = true,
    val handled: Int = 0,
    val removed: Int = 0,
    val bytes: Long = 0,
    val unknown: Int = 0,
    /** The run broke off; what was removed until then is not known. */
    val broken: Boolean = false,
)

internal data class LargeState(
    val source: Source = Source.Media,
    val mediaAccess: MediaAccess = MediaAccess.None,
    val allFiles: AccessState = AccessState.Needed,
    val folder: Folder? = null,
    val minBytes: Long = THRESHOLDS[2],
    val loading: Boolean = false,
    val cancelled: Boolean = false,
    val failed: Boolean = false,
    val files: List<LargeFile> = emptyList(),
    val unreadable: Int = 0,
    val selected: Set<String> = emptySet(),
    /** Set while the user is asked to confirm a removal. */
    val preview: Preview? = null,
    /** Set while the user is asked to confirm opening it. */
    val opening: LargeFile? = null,
    val deletion: Deletion? = null,
    val notice: Notice? = null,
    /** The system's own dialog, to be launched once. */
    val request: PendingIntent? = null,
) {
    /** Whether [source] can be listed now. */
    val available: Boolean
        get() =
            when (source) {
                Source.Media -> mediaAccess != MediaAccess.None
                Source.Folder -> folder != null
                Source.Downloads -> allFiles == AccessState.Granted
            }

    val deleting: Boolean get() = deletion?.running == true

    fun bytesOf(keys: Collection<String>): Long {
        val wanted = keys.toSet()
        return files.filter { it.key in wanted }.sumOf { it.bytes }
    }
}

private fun MediaFile.listed() =
    LargeFile(
        key = item.uri.toString(),
        name = name ?: item.uri.lastPathSegment.orEmpty(),
        folder = folder.orEmpty(),
        bytes = item.bytes,
        modifiedMillis = item.date.toEpochMilli(),
        uri = item.uri,
    )

/** F11. A listing ends with the screen; a confirmed removal runs to its end on [work], so History gets the real count. */
internal class LargeFilesViewModel(
    private val media: MediaSource,
    private val remover: MediaRemover,
    private val store: LargeFilesStore,
    private val safety: Safety,
    val allFiles: AccessProvider,
    private val work: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : ViewModel() {
    private val current = MutableStateFlow(LargeState())
    val state: StateFlow<LargeState> = current.asStateFlow()

    private var listing: Job? = null
    private var loaded = false

    @Volatile
    private var stop = false

    @Volatile
    private var answer: CompletableDeferred<Boolean>? = null

    @Volatile
    private var cleared = false

    /** On every return to the screen: access changes in system settings, and files change in other apps. */
    fun resume() {
        allFiles.refresh()
        val before = current.value
        current.update { it.copy(mediaAccess = media.access(), allFiles = allFiles.state.value) }
        val now = current.value
        when {
            now.deleting -> Unit

            !loaded || before.mediaAccess != now.mediaAccess || before.available != now.available -> load()

            now.source != Source.Media -> prune()

            // Which photos are allowed can change while access stays partial, and MediaStore says nothing.
            now.mediaAccess == MediaAccess.Selected && !now.cancelled && !now.failed -> collect(now)
        }
    }

    fun show(source: Source) {
        if (current.value.deleting || source == current.value.source) return
        current.update { it.copy(source = source) }
        load()
    }

    fun threshold(minBytes: Long) {
        if (current.value.deleting || minBytes == current.value.minBytes) return
        current.update { it.copy(minBytes = minBytes) }
        load()
    }

    fun pick(tree: Uri) {
        val folder = store.folder(tree)
        if (folder == null) {
            current.update { it.copy(notice = Notice.PickRefused) }
            return
        }
        current.update { it.copy(folder = folder, source = Source.Folder) }
        load()
    }

    /** Lists the shown source again. The selection and any result are dropped with the old list. */
    fun load() {
        if (current.value.deleting) return
        loaded = true
        listing?.cancel()
        current.update {
            it.copy(
                loading = it.available,
                cancelled = false,
                failed = false,
                files = emptyList(),
                unreadable = 0,
                selected = emptySet(),
                preview = null,
                opening = null,
                deletion = null,
                notice = null,
            )
        }
        val asked = current.value
        if (asked.available) collect(asked)
    }

    // Keeps what is on screen: show() drops only what is no longer listed.
    private fun collect(asked: LargeState) {
        listing?.cancel()
        listing =
            viewModelScope.launch {
                try {
                    when (asked.source) {
                        // Stays collected: MediaStore says when something changed.
                        Source.Media -> media.largest(asked.minBytes).collect { list -> show(Listing(list.map { it.listed() })) }

                        Source.Folder -> show(store.inFolder(requireNotNull(asked.folder), asked.minBytes))

                        Source.Downloads -> show(store.downloads(asked.minBytes))
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: AccessLost) {
                    allFiles.refresh()
                    current.update { it.copy(loading = false, allFiles = allFiles.state.value) }
                } catch (_: Exception) {
                    // Such as a provider's own error, or a permission taken away.
                    current.update { it.copy(loading = false, failed = true) }
                }
            }
    }

    private fun show(listing: Listing) =
        current.update { state ->
            val keys = listing.files.mapTo(HashSet()) { it.key }
            // What was removed here is not news.
            val vanished = !state.loading && state.deletion == null && state.files.any { it.key !in keys }
            state.copy(
                loading = false,
                files = listing.files,
                unreadable = listing.unreadable,
                selected = state.selected.filterTo(HashSet()) { it in keys },
                // A question about files that changed is asked again.
                preview = state.preview?.takeIf { preview -> preview.keys.all { it in keys } },
                opening = state.opening?.takeIf { it.key in keys },
                notice = if (vanished) Notice.Gone else state.notice,
            )
        }

    fun cancel() {
        listing?.cancel()
        current.update { it.copy(loading = false, cancelled = true) }
    }

    private fun prune() {
        val listed = current.value.files
        viewModelScope.launch(Dispatchers.IO) {
            val gone = listed.filterNot(store::exists).mapTo(HashSet()) { it.key }
            if (gone.isNotEmpty()) drop(gone)
        }
    }

    private fun drop(gone: Set<String>) =
        current.update { state ->
            // Checked against an older list: another source is shown by now, or a delete is under way.
            if (state.deleting || state.files.none { it.key in gone }) return@update state
            state.copy(
                files = state.files.filterNot { it.key in gone },
                selected = state.selected - gone,
                preview = state.preview?.takeIf { preview -> preview.keys.none { it in gone } },
                opening = state.opening?.takeIf { it.key !in gone },
                notice = Notice.Gone,
            )
        }

    fun select(keys: Set<String>) = current.update { if (it.deleting || it.preview != null) it else it.copy(selected = keys) }

    fun review() =
        current.update {
            if (it.deleting || it.loading) return@update it
            it.copy(
                preview = safety.preview(LARGE_FILES, it.selected).takeIf { preview -> preview.keys.isNotEmpty() },
                deletion = null,
                notice = null,
            )
        }

    fun dismiss() = current.update { it.copy(preview = null) }

    fun askOpen(file: LargeFile) {
        if (current.value.deleting) return
        current.update { it.copy(opening = file, notice = null) }
    }

    fun dismissOpen() = current.update { it.copy(opening = null) }

    /** The file to open, once the user confirmed it; null when it is gone by now. */
    fun confirmOpen(): LargeFile? {
        val file = current.value.opening ?: return null
        current.update { it.copy(opening = null) }
        if (current.value.source != Source.Media && !store.exists(file)) {
            drop(setOf(file.key))
            return null
        }
        return file
    }

    fun openFailed() = current.update { it.copy(notice = Notice.OpenFailed) }

    /** Only from the user's confirming tap. */
    fun confirm() {
        val shown = current.value
        val preview = shown.preview ?: return
        val confirmation = preview.confirm() ?: return
        val trash = shown.source == Source.Media
        val files = shown.files.associateBy { it.key }
        stop = false
        current.update { it.copy(preview = null, deletion = Deletion(preview.keys.size, trash)) }
        work.launch {
            val finished =
                try {
                    if (trash) trash(confirmation, preview.keys.size) else delete(confirmation, files)
                    true
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    false
                }
            current.update {
                it.copy(deletion = it.deletion?.copy(running = false, broken = !finished), selected = emptySet(), request = null)
            }
            // MediaStore tells its own changes; a folder does not.
            if (!trash) relist()
        }
    }

    private suspend fun trash(
        confirmation: Confirmation,
        total: Int,
    ) {
        val outcome =
            remover.remove(safety, confirmation, RemovalKind.Trash) { request ->
                val asked = CompletableDeferred<Boolean>()
                answer = asked
                // The screen went away before the request was ready: nobody is left to answer.
                if (cleared) asked.cancel()
                current.update { it.copy(request = request) }
                asked.await()
            } ?: return
        val gone = outcome.removed.mapTo(HashSet()) { it.toString() }
        current.update {
            it.copy(
                files = it.files.filterNot { file -> file.key in gone },
                deletion =
                    Deletion(
                        total,
                        trash = true,
                        handled = total,
                        removed = gone.size,
                        bytes = outcome.removedBytes,
                        unknown = outcome.unknown.size,
                    ),
            )
        }
    }

    /** The system dialog was launched: not again after a recreation. */
    fun requestLaunched() = current.update { it.copy(request = null) }

    fun answered(allowed: Boolean) {
        answer?.complete(allowed)
    }

    private suspend fun delete(
        confirmation: Confirmation,
        files: Map<String, LargeFile>,
    ) {
        safety.execute(confirmation) { keys ->
            var handled = 0
            var bytes = 0L
            val gone = HashSet<String>()
            for (key in keys) {
                if (stop) break
                val file = files[key]
                if (file != null && store.delete(file)) {
                    gone += key
                    bytes += file.bytes
                }
                handled++
                current.update { it.copy(deletion = it.deletion?.copy(handled = handled, removed = gone.size, bytes = bytes)) }
            }
            current.update { it.copy(files = it.files.filterNot { file -> file.key in gone }) }
            val status =
                when {
                    gone.size == keys.size -> ActionStatus.Done
                    stop && gone.isEmpty() -> ActionStatus.Cancelled
                    gone.isEmpty() -> ActionStatus.Interrupted
                    else -> ActionStatus.Partial
                }
            val reported = Measurement(bytes, MeasuredBy.Reported, Instant.now()).takeIf { gone.isNotEmpty() }
            ActionResult(status, gone.size, reported)
        }
    }

    // The list after a removal, keeping the result on screen.
    private fun relist() {
        val result = current.value.deletion
        viewModelScope.launch(Dispatchers.Main.immediate) {
            load()
            current.update { it.copy(deletion = result) }
        }
    }

    /** Ends a deletion after the file in hand. */
    fun stopDeleting() {
        stop = true
    }

    override fun onCleared() {
        // An unanswered system dialog: what it did is not known, and `media` records it so.
        cleared = true
        answer?.cancel()
    }
}
