package io.github.tutushubham.phoneoptimizer.advanced.clearcache

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import io.github.tutushubham.safety.HistoryStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant

/** The id of the cache feature in both flavors, so links and History name one thing. */
internal val CACHE = FeatureId("cache-helper")

internal enum class Outcome { Freed, Unchanged, Unmeasured, Cancelled, Unavailable }

private const val BUSY = "busy"
private const val BEFORE = "before"
private const val OUTCOME = "outcome"
private const val FREED = "freed"
private const val OPEN = "open"

// Six seconds in all.
private const val POLL_MILLIS = 500L
private const val POLLS = 12

/**
 * One run: measure, let Android's dialog clear, measure again. [measure] is the cache Android reports for shared
 * storage, or null when it cannot be read; a free-space difference is never used (#121). Kept in [saved] because
 * the process can be recreated while the dialog is up.
 */
internal class ClearCacheViewModel(
    private val history: HistoryStore,
    private val saved: SavedStateHandle,
    private val measure: () -> Long?,
    private val now: () -> Instant = Instant::now,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val pause: suspend (Long) -> Unit = { delay(it) },
) : ViewModel() {
    val busy: StateFlow<Boolean> = saved.getStateFlow(BUSY, false)
    val outcome: StateFlow<String?> = saved.getStateFlow(OUTCOME, null)
    val freed: Long get() = saved[FREED] ?: 0L

    /** Android's dialog is still to be opened. The screen that is alive then opens it, not the one that was tapped. */
    val openDialog: StateFlow<Boolean> = saved.getStateFlow(OPEN, false)

    fun opening() {
        saved[OPEN] = false
    }

    fun begin() {
        if (busy.value) return
        saved[BUSY] = true
        saved[OUTCOME] = null
        viewModelScope.launch {
            saved[BEFORE] = withContext(io) { measure() }
            saved[OPEN] = true
        }
    }

    fun unavailable() {
        saved[BUSY] = false
        saved[OUTCOME] = Outcome.Unavailable.name
    }

    fun finished(cleared: Boolean) {
        if (!busy.value) return
        // Leaving the screen must not drop the History entry of a clean that already happened.
        viewModelScope.launch(NonCancellable) {
            val before: Long? = saved[BEFORE]
            val after = if (cleared && before != null) settled(before) else null
            val drop = if (before != null && after != null) before - after else null
            val result =
                when {
                    !cleared -> Outcome.Cancelled
                    drop == null -> Outcome.Unmeasured
                    drop > 0 -> Outcome.Freed
                    else -> Outcome.Unchanged
                }
            val at = now()
            saved[FREED] = drop?.coerceAtLeast(0) ?: 0L
            saved[OUTCOME] = result.name
            saved[BUSY] = false
            val status =
                when (result) {
                    Outcome.Cancelled -> ActionStatus.Cancelled
                    Outcome.Unmeasured -> ActionStatus.Unverified
                    else -> ActionStatus.Done
                }
            val measured = drop?.takeIf { it > 0 }?.let { Measurement(it, Source.Measured, at) }
            try {
                // The count is 0: Android does not say how many files or apps it cleared.
                history.add(HistoryEntry(CACHE, at, ActionResult(status, 0, measured)))
            } catch (_: IOException) {
                // The result stays on screen; History is only a log.
            }
        }
    }

    /**
     * Android answers its dialog before it has finished deleting, so one read right away sees the old figure.
     * Reads until the figure has dropped below [before] and stopped moving, or for [POLLS] reads.
     */
    private suspend fun settled(before: Long): Long? {
        var last = withContext(io) { measure() } ?: return null
        repeat(POLLS) {
            pause(POLL_MILLIS)
            val next = withContext(io) { measure() } ?: return last
            if (next == last && next < before) return next
            last = next
        }
        return last
    }
}
