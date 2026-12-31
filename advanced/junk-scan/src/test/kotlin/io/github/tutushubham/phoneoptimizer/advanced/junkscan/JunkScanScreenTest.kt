package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import android.content.Context
import android.os.Looper
import android.provider.Settings
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.safety.Safety
import io.github.tutushubham.testing.FakeAccessProvider
import io.github.tutushubham.testing.bookFold
import io.github.tutushubham.testing.tabletopFold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowStatFs
import java.io.File

/** F9.2, F9.3, X10: the screen over real files, the real `Safety` and a recorded history. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class JunkScanScreenTest {
    @get:Rule(order = 0)
    val temporary = TemporaryFolder()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private lateinit var phone: Phone
    private val history = FakeHistory()
    private val access = FakeAccessProvider(AccessId.AllFiles, granted = true)
    private lateinit var model: JunkScanViewModel

    @Before
    fun seed() {
        phone = Phone(temporary.root)
        phone.file("Download/a.tmp", 1_000)
        phone.file("Download/b.log", 2_000)
        phone.folder("Download/empty")
    }

    private fun open() {
        if (!access.granted) phone.accessChecksLeft = 0
        model = JunkScanViewModel(phone.storage(), Safety(phone.rules, history), access)
        compose.setContent { JunkScanRoute(model) }
    }

    // The view model comes back from its IO thread through the real main looper, which waitUntil does not run.
    private fun waitFor(phase: Phase) {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            model.state.value.phase == phase
        }
        compose.waitForIdle()
    }

    private fun scan() {
        tap("Scan")
        waitFor(Phase.Results)
        // Most tests read paths, which every row of the list shows.
        if (model.state.value.findings
                .isNotEmpty()
        ) {
            tap("Show as list")
        }
    }

    private fun tap(text: String) = compose.onNode(hasText(text) and hasClickAction()).performClick()

    private fun row(path: String) = compose.onNode(hasText(phone.key(path)) and hasClickAction())

    private fun measured() =
        history.entries.value
            .single()
            .result.measured
            ?.value

    private fun exists(path: String) = File(phone.root, path).exists()

    @Test
    fun nothingIsPreselectedAndNothingIsDeletedWithoutTheConfirmingTap() {
        open()
        scan()
        row("Download/a.tmp").assertIsOff()
        compose.onNodeWithText("Review").assertIsNotEnabled()
        row("Download/a.tmp").performClick().assertIsOn()
        tap("Review")
        compose.onNodeWithText("1 file, 1.0 kB (estimate)").assertExists()
        assertTrue(exists("Download/a.tmp"))
        tap("Cancel")
        assertNull(model.state.value.preview)
        assertTrue(exists("Download/a.tmp"))
        assertEquals(emptyList<Any>(), history.entries.value)
    }

    @Test
    fun aConfirmedDeletionTakesOnlyTheSelectionAndIsInHistoryOnce() {
        open()
        scan()
        row("Download/a.tmp").performClick()
        row("Download/empty/").performClick()
        tap("Review")
        compose.onNodeWithText("1 empty folder").assertExists()
        compose.runOnIdle { model.confirm() }
        // A second tap on the same question does nothing.
        compose.runOnIdle { model.confirm() }
        waitFor(Phase.Done)
        compose.onNodeWithText("Deleted 2 of 2, freed 1.0 kB (measured).").assertExists()
        assertFalse(exists("Download/a.tmp"))
        assertFalse(exists("Download/empty"))
        assertTrue(exists("Download/b.log"))
        compose.waitUntil(5_000) { history.entries.value.isNotEmpty() }
        val entry = history.entries.value.single()
        assertEquals(JUNK_SCAN, entry.feature)
        assertEquals(ActionStatus.Done, entry.result.status)
        assertEquals(2, entry.result.count)
        assertEquals(1_000L, entry.result.measured?.value)
    }

    @Test
    fun freeSpaceThatChangesForAnotherReasonIsNotCounted() {
        fun freeBlocks(blocks: Int) = ShadowStatFs.registerStats(phone.rules.sharedRoot, 10_000, blocks, blocks)
        freeBlocks(100)
        // Another app gives up space while the files are deleted: the access check runs in the middle of the run.
        var meanwhile = {}
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = junkStorage(context, phone.rules) { true.also { meanwhile() } }
        model = JunkScanViewModel(storage, Safety(phone.rules, history), access)
        compose.setContent { JunkScanRoute(model) }
        scan()
        row("Download/a.tmp").performClick()
        row("Download/b.log").performClick()
        meanwhile = { freeBlocks(9_000) }
        tap("Review")
        compose.runOnIdle { model.confirm() }
        waitFor(Phase.Done)
        compose.onNodeWithText("Deleted 2 of 2, freed 3.0 kB (measured).").assertExists()
        compose.waitUntil(5_000) { history.entries.value.isNotEmpty() }
        assertEquals(3_000L, measured())
    }

    private fun deleteBothWithReadings(freeSpace: () -> Long?) {
        model = JunkScanViewModel(phone.storage(), Safety(phone.rules, history), access, freeSpace = freeSpace)
        compose.setContent { JunkScanRoute(model) }
        scan()
        row("Download/a.tmp").performClick()
        row("Download/b.log").performClick()
        tap("Review")
        compose.runOnIdle { model.confirm() }
        waitFor(Phase.Done)
    }

    @Test
    fun theResultShowsTheReadingsFromBeforeAndAfterAsReported() {
        // The reading says which side of the deletion it was taken on.
        deleteBothWithReadings { if (exists("Download/a.tmp")) 5_000_000 else 7_000_000 }
        compose.onNode(hasText("Free space before") and hasText(isolated("5.0 MB"))).assertExists()
        compose.onNode(hasText("Free space now") and hasText(isolated("7.0 MB"))).assertExists()
        // The measured figure stays the deleted files' own sizes, not the difference of the readings.
        compose.onNodeWithText("Deleted 2 of 2, freed 3.0 kB (measured).").assertExists()
        compose.onNodeWithText("need not differ", substring = true).assertExists()
        // The blocks have shrunk away.
        compose.onNodeWithTag(BLOCKS_TAG).assertDoesNotExist()
        assertEquals(
            listOf(2_000L, 1_000L),
            blocks(
                model.state.value.deletion!!
                    .deletedSizes,
            ),
        )
    }

    @Test
    fun noReadingsNoResultCard() {
        deleteBothWithReadings { null }
        compose.onNodeWithText("Free space before").assertDoesNotExist()
        compose.onNodeWithText("Deleted 2 of 2, freed 3.0 kB (measured).").assertExists()
    }

    @Test
    fun aReadingThatFailsDoesNotStopTheDeletion() {
        deleteBothWithReadings { throw IllegalStateException("no reading") }
        compose.onNodeWithText("Deleted 2 of 2, freed 3.0 kB (measured).").assertExists()
        compose.onNodeWithText("Free space before").assertDoesNotExist()
        assertFalse(exists("Download/b.log"))
    }

    @Test
    fun aRunThatRemovedNothingHasNoResultCard() {
        model = JunkScanViewModel(phone.storage(), Safety(phone.rules, history), access, freeSpace = { 5_000_000 })
        compose.setContent { JunkScanRoute(model) }
        scan()
        row("Download/b.log").performClick()
        tap("Review")
        phone.file("Download/b.log", 9)
        compose.runOnIdle { model.confirm() }
        waitFor(Phase.Done)
        compose.onNodeWithText("Free space before").assertDoesNotExist()
    }

    @Test
    fun manyFilesAreSevenBlocksAndTheRestAsOne() {
        assertEquals(listOf(10L, 9, 8, 7, 6, 5, 4, 6), blocks((1L..10L).toList() + 0L))
    }

    private val done =
        JunkState(
            phase = Phase.Done,
            deletion = Deletion(2, 2, 2, 3_000, deletedSizes = listOf(2_000, 1_000), freeBefore = 5_000_000, freeAfter = 7_000_000),
        )

    @Test
    fun theBlocksPlayOnceAndNotAgainWhenTheLayoutChanges() {
        var info by mutableStateOf(AdaptiveInfo.of(360.dp, 800.dp, null))
        compose.mainClock.autoAdvance = false
        compose.setContent { DsTheme(colorScheme = lightColorScheme()) { JunkScanScreen(done, JunkScanActions(), info = info) } }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag(BLOCKS_TAG).assertExists()
        // Unfolding mid-way draws the screen in other panes: the result is there, the blocks do not start over.
        info = AdaptiveInfo.of(700.dp, 800.dp, null)
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag(BLOCKS_TAG).assertDoesNotExist()
        compose.onNodeWithText("Free space now").assertExists()
    }

    @Test
    fun reducedMotionHasNoBlocks() {
        val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        compose.mainClock.autoAdvance = false
        compose.setContent { DsTheme(colorScheme = lightColorScheme()) { JunkScanScreen(done, JunkScanActions()) } }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag(BLOCKS_TAG).assertDoesNotExist()
        compose.onNodeWithText("Free space before").assertExists()
    }

    @Test
    fun aDeleteThatRemovesNothingIsNotRecordedAsPartlyDone() {
        open()
        scan()
        row("Download/b.log").performClick()
        tap("Review")
        phone.file("Download/b.log", 9)
        compose.runOnIdle { model.confirm() }
        waitFor(Phase.Done)
        assertTrue(exists("Download/b.log"))
        assertEquals(
            ActionStatus.Interrupted,
            history.entries.value
                .single()
                .result.status,
        )
    }

    @Test
    fun aFileThatCannotBeDeletedIsNamedWithTheReason() {
        open()
        scan()
        row("Download/a.tmp").performClick()
        row("Download/b.log").performClick()
        phone.file("Download/b.log", 9)
        tap("Review")
        compose.mainClock.advanceTimeBy(READ_MILLIS + 100)
        tap("Delete 2 items")
        waitFor(Phase.Done)
        compose.onNodeWithText("${phone.key("Download/b.log")}: changed since the scan").assertExists()
        assertTrue(exists("Download/b.log"))
        // Only a.tmp was deleted, so only its size counts.
        assertEquals(1_000L, measured())
        assertEquals(
            ActionStatus.Partial,
            history.entries.value
                .single()
                .result.status,
        )
        assertEquals(
            1,
            history.entries.value
                .single()
                .result.count,
        )
    }

    @Test
    fun noMatchSaysWhatWasSearchedAndWhatWasNot() {
        listOf("Download/a.tmp", "Download/b.log", "Download/empty").forEach { File(phone.root, it).delete() }
        phone.file("Download/kept.pdf")
        open()
        scan()
        compose.onNodeWithText("Searched shared storage and this app's own cache: 0 files matched.").assertExists()
        compose.onNodeWithText("Not searched:", substring = true).assertExists()
        compose.onNodeWithText("leftovers of removed apps", substring = true).assertExists()
    }

    @Test
    fun withoutTheAccessTheScanIsReducedAndTheDisclosureComesFirst() {
        access.granted = false
        access.refresh()
        open()
        compose.onNodeWithText("Pick a folder").assertIsEnabled()
        tap("Allow all files access")
        compose.onNodeWithText("Allow all files access?").assertExists()
        assertEquals(0, access.requests)
        tap("Not now")
        assertEquals(0, access.requests)
        scan()
        compose.onNodeWithText("Searched this app's own cache: 0 files matched.").assertExists()
        compose.onNodeWithText("empty folders", substring = true).assertExists()
    }

    @Test
    fun accessTurnedOffDuringAScanIsSaid() {
        phone.accessChecksLeft = 1
        open()
        scan()
        compose.onNodeWithText("Stopped: access was turned off.", substring = true).assertExists()
        row("Download/a.tmp").assertExists()
        compose.onNodeWithText(phone.key("Download/empty/")).assertDoesNotExist()
    }

    @Test
    fun aProviderErrorOrALostGrantEndsTheScanWithWhatWasFound() {
        val documents = FakeDocuments.install()
        documents.files += mapOf("primary:Work" to null)
        phone.file("Android/data/$OWN_PACKAGE/cache/c.bin")
        access.granted = false
        access.refresh()
        open()
        compose.runOnIdle { model.pick(FakeDocuments.tree("primary:Work")) }
        documents.error = IllegalStateException("provider")
        scan()
        compose.onNodeWithText("The scan stopped early.", substring = true).assertExists()
        row("Android/data/$OWN_PACKAGE/cache/c.bin").assertExists()

        documents.error = SecurityException("no grant")
        tap("Scan again")
        waitFor(Phase.Results)
        compose.onNodeWithText("Stopped: access was turned off.", substring = true).assertExists()
    }

    private fun bounds(text: String) = compose.onNode(hasText(text) and hasClickAction()).fetchSemanticsNode().boundsInRoot

    @Test
    @Config(qualifiers = "w800dp-h640dp-mdpi")
    // Real font sizes: the buttons are where a device has them.
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theTapThatOpensTheQuestionInTabletopCannotAlsoAnswerIt() {
        val keys = setOf(phone.key("Download/a.tmp"), phone.key("Download/empty/"))
        val safety = Safety(phone.rules, history)
        var state by mutableStateOf(results().copy(selected = keys))
        var confirmed = 0
        val actions =
            JunkScanActions(
                onReview = { state = state.copy(preview = safety.preview(JUNK_SCAN, keys)) },
                onDismiss = { state = state.copy(preview = null) },
                onConfirm = { confirmed++ },
            )
        compose.setContent { JunkScanScreen(state, actions, info = AdaptiveInfo.of(800.dp, 640.dp, tabletopFold(800, 640))) }

        // A point that is on Review now and on Delete once the question is there.
        val review = bounds("Review")
        tap("Review")
        val both = review.intersect(bounds("Delete 2 items"))
        assertTrue("the buttons no longer overlap: $both", both.width > 0 && both.height > 0)
        tap("Cancel")

        fun tapThere() = compose.onRoot().performTouchInput { click(both.center) }
        tapThere()
        assertNotNull(state.preview)
        tapThere()
        tapThere()
        assertEquals(0, confirmed)

        // The early taps have not used the question up.
        compose.mainClock.advanceTimeBy(READ_MILLIS + 100)
        tapThere()
        tapThere()
        assertEquals(1, confirmed)
    }

    private fun results(): JunkState {
        val findings = List(12) { Finding("/storage/emulated/0/Download/a-rather-long-name-$it.tmp", Category.TempAndLog, 1_000, 0) }
        return JunkState(AccessState.Granted, phase = Phase.Results, scanned = ScanScope.AllFiles, findings = findings)
    }

    @Test
    @Config(qualifiers = "w800dp-h640dp")
    fun theOpenQuestionSurvivesFoldsAndIsAskedInThePane() {
        val key = phone.key("Download/a.tmp")
        val preview = Safety(phone.rules, history).preview(JUNK_SCAN, listOf(key))
        val state = results().copy(selected = setOf(key), preview = preview)
        val flat = AdaptiveInfo.of(800.dp, 640.dp, null)
        var info by mutableStateOf(flat)
        compose.setContent { JunkScanScreen(state, JunkScanActions(), info = info) }
        listOf(
            flat,
            AdaptiveInfo.of(800.dp, 640.dp, bookFold(800, 640)),
            AdaptiveInfo.of(800.dp, 640.dp, tabletopFold(800, 640)),
        ).forEach {
            info = it
            compose.onNode(hasText("Delete 1 item") and hasClickAction()).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun reviewStaysReachableAtDoubleFont() {
        val state = results().let { it.copy(selected = setOf(it.findings.first().key)) }
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                JunkScanScreen(state, JunkScanActions())
            }
        }
        compose.onNodeWithText("Review").assertIsDisplayed()
        compose.onNode(hasText(state.findings.first().key) and hasClickAction()).assertIsDisplayed()
    }
}
