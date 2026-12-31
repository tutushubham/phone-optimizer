package io.github.tutushubham.phoneoptimizer.advanced.clearcache

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.model.Source
import io.github.tutushubham.safety.HistoryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

private class FakeHistory : HistoryStore {
    override val entries = MutableStateFlow(emptyList<HistoryEntry>())

    override suspend fun add(entry: HistoryEntry) {
        entries.value += entry
    }

    override suspend fun clear() {
        entries.value = emptyList()
    }
}

/** #119: nothing is cleared without the confirmation; freed space is shown only as measured. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ClearCacheTest {
    @get:Rule
    val compose = createComposeRule()

    private val history = FakeHistory()
    private var cached: Long? = 0

    // What the next reads return, before they settle on [cached].
    private val readings = ArrayDeque<Long>()
    private var dialogs = 0
    private var allowed = 0
    private val saved = SavedStateHandle()
    private val model by lazy { ClearCacheViewModel(history, saved, { read() }, { Instant.EPOCH }, Dispatchers.Unconfined, pause = {}) }

    private fun read() = readings.removeFirstOrNull() ?: cached

    private fun open(access: AccessState = AccessState.Granted) {
        compose.setContent {
            ClearCacheRoute(model, access, usage = AccessState.Granted, onAllow = { allowed++ }, onAllowUsage = {}) {
                dialogs++
                true
            }
        }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun shows(text: String) = compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()

    private fun confirm() {
        tap("Clear cache")
        compose.onNodeWithText("Continue").performClick()
        compose.waitForIdle()
    }

    private fun finish(cleared: Boolean) {
        compose.runOnIdle { model.finished(cleared) }
        compose.waitForIdle()
    }

    @Test
    fun noSystemDialogBeforeTheConfirmationWhichNamesOtherApps() {
        open()
        tap("Clear cache")
        compose.onNodeWithText("cached files of other apps", substring = true).assertIsDisplayed()
        assertEquals(0, dialogs)
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, dialogs)
        confirm()
        assertEquals(1, dialogs)
    }

    @Test
    fun withoutAllFilesAccessItAsksAndClearsNothing() {
        open(AccessState.Needed)
        compose.onNodeWithText("Clear cache").assertDoesNotExist()
        tap("Allow all files access")
        assertEquals(1, allowed)
        assertEquals(0, dialogs)
    }

    @Test
    fun theMeasuredDropIsShownAndRecorded() {
        cached = 5_000_000
        open()
        confirm()
        cached = 1_000_000
        finish(cleared = true)
        shows("4.0 MB freed (measured)")
        val result =
            history.entries.value
                .single()
                .result
        assertEquals(ActionStatus.Done, result.status)
        assertEquals(4_000_000L, result.measured?.value)
        assertEquals(Source.Measured, result.measured?.source)
    }

    // Android answers OK first and deletes afterwards (seen on API 35).
    @Test
    fun aClearStillRunningWhenAndroidAnswersIsWaitedFor() {
        cached = 5_000_000
        open()
        confirm()
        readings.addAll(listOf(5_000_000, 5_000_000, 3_000_000, 1_000_000))
        cached = 1_000_000
        finish(cleared = true)
        shows("4.0 MB freed (measured)")
        assertEquals(
            4_000_000L,
            history.entries.value
                .single()
                .result.measured
                ?.value,
        )
    }

    @Test
    fun noDropIsNoMeasurableChange() {
        cached = 1_000
        open()
        confirm()
        cached = 2_000
        finish(cleared = true)
        shows("No measurable change")
        assertEquals(
            ActionStatus.Done,
            history.entries.value
                .single()
                .result.status,
        )
        assertNull(
            history.entries.value
                .single()
                .result.measured,
        )
    }

    @Test
    fun withoutAMeasurementTheResultIsUnverified() {
        cached = null
        open()
        confirm()
        finish(cleared = true)
        shows("Cleared. The amount could not be measured.")
        assertEquals(
            ActionStatus.Unverified,
            history.entries.value
                .single()
                .result.status,
        )
    }

    @Test
    fun cancellingAndroidsDialogIsRecordedAsCancelled() {
        open()
        confirm()
        finish(cleared = false)
        shows("Cancelled. Nothing was deleted.")
        assertEquals(
            ActionStatus.Cancelled,
            history.entries.value
                .single()
                .result.status,
        )
    }

    @Test
    fun aPhoneWithoutTheDialogSaysSoAndRecordsNothing() {
        compose.setContent {
            ClearCacheRoute(model, AccessState.Granted, AccessState.Granted, onAllow = {}, onAllowUsage = {}) { false }
        }
        confirm()
        shows("This phone could not open the cache dialog.")
        assertEquals(emptyList<HistoryEntry>(), history.entries.value)
    }

    @Test
    fun aDialogStillToBeOpenedIsOpenedByTheNextScreenOnce() {
        model.begin()
        open()
        compose.waitForIdle()
        assertEquals(1, dialogs)
    }

    @Test
    fun aResultAfterTheProcessWasRecreatedStillMeasures() {
        cached = 3_000_000
        model.begin()
        compose.waitForIdle()
        cached = 0
        ClearCacheViewModel(history, saved, { cached }, { Instant.EPOCH }, Dispatchers.Unconfined, pause = {}).finished(true)
        compose.waitForIdle()
        assertEquals(
            3_000_000L,
            history.entries.value
                .single()
                .result.measured
                ?.value,
        )
    }
}
