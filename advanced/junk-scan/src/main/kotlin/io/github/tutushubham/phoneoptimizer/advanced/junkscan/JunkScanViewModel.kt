package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import io.github.tutushubham.safety.Preview
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.CancellationException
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

internal val JUNK_SCAN = FeatureId("junk-scan")

internal enum class Phase { Idle, Scanning, Results, Deleting, Done }

internal enum class ScanEnd { Complete, Cancelled, AccessLost, Failed }

internal data class Deletion(
    val total: Int,
    val handled: Int = 0,
    val deleted: Int = 0,
    val freedBytes: Long? = null,
    /** The size of each deleted file. */
    val deletedSizes: List<Long> = emptyList(),
    /** The phone's free space as it reported it just before and just after the run. Other apps move it too. */
    val freeBefore: Long? = null,
    val freeAfter: Long? = null,
    val failures: List<Pair<String, DeleteFailure>> = emptyList(),
    /** The run broke off; what was deleted until then is not known. */
    val broken: Boolean = false,
)

internal data class JunkState(
    val access: AccessState = AccessState.Needed,
    val folder: ScanScope.Folder? = null,
    val folderRefused: Boolean = false,
    val phase: Phase = Phase.Idle,
    /** What the shown results looked at. */
    val scanned: ScanScope = ScanScope.OwnCache,
    val end: ScanEnd = ScanEnd.Complete,
    val checked: Int = 0,
    val found: Int = 0,
    val unreadable: Int = 0,
    val findings: List<Finding> = emptyList(),
    val selected: Set<String> = emptySet(),
    /** Set while the user is asked to confirm. */
    val preview: Preview? = null,
    val deletion: Deletion? = null,
) {
    /** What the next scan looks at. */
    val scope: ScanScope get() = if (access == AccessState.Granted) ScanScope.AllFiles else folder ?: ScanScope.OwnCache

    fun bytesOf(keys: Collection<String>): Long {
        val wanted = keys.toSet()
        return findings.filter { it.key in wanted }.sumOf { it.sizeBytes }
    }
}

/** F9. A scan ends with the screen; a confirmed deletion runs to its end on [work], so History always gets the real count. */
internal class JunkScanViewModel(
    private val storage: JunkStorage,
    private val safety: Safety,
    val access: AccessProvider,
    private val work: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val freeSpace: () -> Long? = { null },
) : ViewModel() {
    private val current = MutableStateFlow(JunkState(access = access.state.value))
    val state: StateFlow<JunkState> = current.asStateFlow()

    private var scan: Job? = null

    @Volatile
    private var stop = false

    fun refreshAccess() {
        access.refresh()
        current.update { it.copy(access = access.state.value) }
    }

    fun pick(tree: Uri) {
        val folder = storage.folder(tree)
        current.update { it.copy(folder = folder ?: it.folder, folderRefused = folder == null) }
    }

    fun scan() {
        val phase = current.value.phase
        if (phase == Phase.Scanning || phase == Phase.Deleting) return
        refreshAccess()
        val scope = current.value.scope
        current.update {
            JunkState(access = it.access, folder = it.folder, phase = Phase.Scanning, scanned = scope)
        }
        val run = ScanRun { checked, found -> current.update { it.copy(checked = checked, found = found) } }
        scan =
            viewModelScope.launch {
                var end = ScanEnd.Failed
                try {
                    storage.scan(scope, run)
                    end = if (run.accessLost) ScanEnd.AccessLost else ScanEnd.Complete
                } catch (cancelled: CancellationException) {
                    end = ScanEnd.Cancelled
                    throw cancelled
                } catch (_: SecurityException) {
                    end = ScanEnd.AccessLost
                } catch (_: Exception) {
                    // Such as a documents provider's own error: what was found until then is shown.
                    end = ScanEnd.Failed
                } finally {
                    current.update {
                        it.copy(
                            phase = Phase.Results,
                            end = end,
                            checked = run.checked,
                            found = run.findings.size,
                            findings = run.findings.sortedByDescending { finding -> finding.sizeBytes },
                            unreadable = run.unreadable.size,
                        )
                    }
                }
            }
    }

    fun cancelScan() {
        scan?.cancel()
    }

    fun select(keys: Set<String>) = current.update { if (it.phase == Phase.Results && it.preview == null) it.copy(selected = keys) else it }

    fun review() =
        current.update {
            if (it.phase != Phase.Results) return@update it
            // Empty when nothing may be deleted: then there is nothing to confirm.
            it.copy(preview = safety.preview(JUNK_SCAN, it.selected).takeIf { preview -> preview.keys.isNotEmpty() })
        }

    fun dismiss() = current.update { it.copy(preview = null) }

    /** Only from the user's confirming tap. */
    fun confirm() {
        val shown = current.value
        val preview = shown.preview ?: return
        val confirmation = preview.confirm() ?: return
        val findings = shown.findings.associateBy { it.key }
        stop = false
        current.update { it.copy(preview = null, phase = Phase.Deleting, deletion = Deletion(preview.keys.size)) }
        work.launch {
            val finished =
                try {
                    safety.execute(confirmation) { keys -> delete(keys.mapNotNull(findings::get), preview.keys.size) } != null
                } catch (_: Exception) {
                    false
                }
            current.update { it.copy(phase = Phase.Done, deletion = it.deletion?.copy(broken = !finished)) }
        }
    }

    /** Ends a deletion after the file in hand. */
    fun stopDeleting() {
        stop = true
    }

    // Only for the result card: a reading that fails must not stop or mislabel a deletion.
    private fun readFreeSpace(): Long? = runCatching(freeSpace).getOrNull()

    private fun delete(
        findings: List<Finding>,
        total: Int,
    ): ActionResult {
        // Only what was deleted counts: the volume's free space also moves with what other apps write.
        var bytes = 0L
        var progress = Deletion(total, freeBefore = readFreeSpace())
        for (finding in findings) {
            if (stop) break
            val failure = storage.delete(finding)
            // [JunkStorage.delete] has just checked that a file still has this size.
            if (failure == null) bytes += finding.sizeBytes
            val sizes = if (failure == null && finding.sizeBytes > 0) progress.deletedSizes + finding.sizeBytes else progress.deletedSizes
            progress =
                progress.copy(
                    handled = progress.handled + 1,
                    deletedSizes = sizes,
                    deleted = progress.deleted + if (failure == null) 1 else 0,
                    failures = if (failure == null) progress.failures else progress.failures + (finding.key to failure),
                )
            current.update { it.copy(deletion = progress) }
        }
        val freed = bytes.takeIf { it > 0 }
        val after = readFreeSpace()
        current.update { it.copy(deletion = progress.copy(freedBytes = freed, freeAfter = after)) }
        val status =
            when {
                progress.deleted == total -> ActionStatus.Done
                stop && progress.deleted == 0 -> ActionStatus.Cancelled
                progress.deleted == 0 -> ActionStatus.Interrupted
                else -> ActionStatus.Partial
            }
        return ActionResult(status, progress.deleted, freed?.let { Measurement(it, Source.Measured, Instant.now()) })
    }
}
