package io.github.tutushubham.phoneoptimizer.advanced.largefiles

import android.app.Activity
import android.content.Context
import android.os.Looper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.media.MediaAccess
import io.github.tutushubham.media.MediaFile
import io.github.tutushubham.media.MediaSource
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.safety.Safety
import io.github.tutushubham.testing.FakeAccessProvider
import io.github.tutushubham.testing.FakeMediaRemover
import io.github.tutushubham.testing.FakeMediaSource
import io.github.tutushubham.testing.bookFold
import io.github.tutushubham.testing.tabletopFold
import io.github.tutushubham.testing.testMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.Executor

/** F11.1, F11.2, X10: the screen over the media fakes and real files, the real `Safety` and a recorded history. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class LargeFilesScreenTest {
    @get:Rule(order = 0)
    val temporary = TemporaryFolder()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val history = FakeHistory()
    private val access = FakeAccessProvider(AccessId.AllFiles)
    private val media = FakeMediaSource(mapOf("Camera" to listOf(testMediaItem(1, bytes = 200_000_000), testMediaItem(2, bytes = 5))))
    private lateinit var model: LargeFilesViewModel
    private var allow = true
    private var dialogs = 0

    // The system's trash dialog, answered as the user would.
    private val systemDialogs =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        dialogs++
                        dispatchResult(requestCode, if (allow) Activity.RESULT_OK else Activity.RESULT_CANCELED, null)
                    }
                }
        }

    private fun open(
        source: MediaSource = media,
        work: CoroutineScope = CoroutineScope(Dispatchers.IO),
    ) {
        val root =
            File(
                "/" +
                    temporary.root.absoluteFile.invariantSeparatorsPath
                        .substringAfter('/'),
            )
        File(root, "Download").mkdirs()
        File(root, "Download/big.zip").writeBytes(ByteArray(10))
        val store =
            LargeFilesStore("io.example.own", root.invariantSeparatorsPath, { access.granted }, context.contentResolver, Dispatchers.IO)
        model = LargeFilesViewModel(source, FakeMediaRemover(context, media), store, Safety({ false }, history), access, work)
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides systemDialogs) { LargeFilesRoute(model) }
        }
    }

    // The view model comes back from its IO thread through the real main looper, which waitUntil does not run.
    private fun waitFor(done: (LargeState) -> Boolean) {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            done(model.state.value)
        }
        compose.waitForIdle()
    }

    private fun confirm(button: String) {
        compose.mainClock.advanceTimeBy(READ_MILLIS + 100)
        compose.onNode(hasText(button) and hasClickAction()).performClick()
    }

    @Test
    fun theLargePhotosAreListedWithTheirFolder() {
        open()
        waitFor { it.files.isNotEmpty() }

        compose.onNodeWithText("1.jpg").assertExists()
        compose.onNodeWithText("2.jpg").assertDoesNotExist()
        compose.onNodeWithText("200 MB, Camera/", substring = true).assertExists()
    }

    @Test
    fun nothingIsRemovedUntilConfirmedAndTheRemovalIsInHistory() {
        open()
        waitFor { it.files.isNotEmpty() }
        compose.onNodeWithText("Review").assertIsNotEnabled()
        compose.onNodeWithText("1.jpg").performClick()
        compose.onNodeWithText("Review").assertIsEnabled().performClick()

        assertEquals(
            1,
            media.library.value
                .getValue("Camera")
                .count { it.id == 1L },
        )
        assertEquals(0, history.entries.value.size)

        confirm("Move 1 file to trash")
        waitFor { it.deletion?.running == false }

        compose.onNodeWithText("Moved 1 file, 200 MB, to the trash.", substring = true).assertExists()
        assertEquals(
            listOf(2L),
            media.library.value
                .getValue("Camera")
                .map { it.id },
        )
        assertEquals(1, history.entries.value.size)
        assertEquals(
            LARGE_FILES,
            history.entries.value
                .single()
                .feature,
        )
    }

    @Test
    fun whenOnlySomePhotosAreAllowedAReturnListsThemAgainAndKeepsTheQuestion() {
        media.currentAccess = MediaAccess.Selected
        // Like MediaStore after a permission change: nothing is emitted until collected again.
        open(
            object : MediaSource by media {
                override fun largest(minBytes: Long) =
                    flow {
                        emit(media.largest(minBytes).first())
                        awaitCancellation()
                    }
            },
        )
        waitFor { it.files.isNotEmpty() }
        compose.onNodeWithText("1.jpg").performClick()
        compose.onNodeWithText("Review").performClick()
        media.library.value = mapOf("Camera" to listOf(testMediaItem(1, bytes = 200_000_000), testMediaItem(3, bytes = 300_000_000)))

        compose.runOnIdle { model.resume() }
        waitFor { it.files.size == 2 }

        assertEquals(
            1,
            model.state.value.preview
                ?.keys
                ?.size,
        )
    }

    @Test
    fun aTapBeforeTheQuestionWasReadRemovesNothing() {
        open()
        waitFor { it.files.isNotEmpty() }
        compose.onNodeWithText("1.jpg").performClick()
        compose.onNodeWithText("Review").performClick()

        compose.onNode(hasText("Move 1 file to trash") and hasClickAction()).performClick()
        compose.waitForIdle()

        assertEquals(0, dialogs)
        assertNull(model.state.value.deletion)
    }

    @Test
    fun whatTheSystemDialogRefusesStays() {
        allow = false
        open()
        waitFor { it.files.isNotEmpty() }
        compose.onNodeWithText("1.jpg").performClick()
        compose.onNodeWithText("Review").performClick()

        confirm("Move 1 file to trash")
        waitFor { it.deletion?.running == false }

        assertEquals(1, dialogs)
        compose.onNodeWithText("1 file was not removed.").assertExists()
        compose.onNodeWithText("1.jpg").assertExists()
        assertEquals(
            ActionStatus.Cancelled,
            history.entries.value
                .single()
                .result.status,
        )
    }

    @Test
    fun atAFoldTheListReviewAndQuestionAreAllThere() {
        val file = LargeFile("/s/Download/a.zip", "a.zip", "Download/", 200_000_000, 0)
        var state by mutableStateOf(
            LargeState(mediaAccess = MediaAccess.Full, files = listOf(file), selected = setOf(file.key)),
        )
        var info by mutableStateOf(AdaptiveInfo.of(800.dp, 640.dp, bookFold(800, 640)))
        compose.setContent { LargeFilesScreen(state, LargeFilesActions(), info = info) }
        for (fold in listOf(bookFold(800, 640), tabletopFold(800, 640))) {
            info = AdaptiveInfo.of(800.dp, 640.dp, fold)
            state = state.copy(preview = null)
            compose.onNodeWithText("a.zip").assertExists()
            compose.onNodeWithText("Review").assertExists()
            state = state.copy(preview = Safety({ false }, history).preview(LARGE_FILES, state.selected))
            compose.onNode(hasText("Move 1 file to trash") and hasClickAction()).assertExists()
        }
    }

    @Test
    fun openingIsAskedFirst() {
        open()
        waitFor { it.files.isNotEmpty() }

        compose.onNodeWithContentDescription("Open 1.jpg").performClick()

        compose.onNodeWithText("Open this file?").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Open this file?").assertDoesNotExist()
        assertNull(model.state.value.opening)
    }

    @Test
    fun withoutAllFilesAccessDownloadsOnlyExplains() {
        open()
        compose.onNodeWithText("Downloads and other folders").performScrollTo().performClick()

        compose.onNodeWithText("Needs all files access").assertExists()
        compose.onNodeWithText("big.zip").assertDoesNotExist()
        compose.onNodeWithText("Allow all files access").assertExists()
    }

    @Test
    fun aDeniedMediaAccessOffersTheGrantAndAFolder() {
        media.currentAccess = MediaAccess.None
        open()
        compose.waitForIdle()

        compose.onNodeWithText("Allow photos and videos").assertExists()
        compose.onNodeWithText("Choose a folder").assertExists()
        compose.onNodeWithText("1.jpg").assertDoesNotExist()
    }

    // The one file in Downloads is selected and the question about it is open.
    private fun askToDeleteTheDownload(work: CoroutineScope = CoroutineScope(Dispatchers.IO)) {
        access.granted = true
        open(work = work)
        compose.onNodeWithText("Downloads and other folders").performScrollTo().performClick()
        model.threshold(1)
        waitFor { it.files.isNotEmpty() }
        compose.onNodeWithText("big.zip").performClick()
        compose.onNodeWithText("Review").performClick()
    }

    private fun recorded() =
        history.entries.value
            .single()
            .result

    @Test
    fun aDeleteThatRemovesNothingIsNotRecordedAsPartlyDone() {
        askToDeleteTheDownload()
        File(temporary.root, "Download/big.zip").delete()

        confirm("Delete 1 file")
        waitFor { it.deletion?.running == false && !it.loading }

        assertEquals(ActionResult(ActionStatus.Interrupted, 0), recorded())
    }

    @Test
    fun stopBeforeTheFirstFileKeepsIt() {
        val queued = ArrayDeque<Runnable>()
        askToDeleteTheDownload(CoroutineScope(Executor { queued.add(it) }.asCoroutineDispatcher()))
        confirm("Delete 1 file")
        compose.onNodeWithText("Stop").performScrollTo().performClick()
        while (queued.isNotEmpty()) queued.removeFirst().run()
        waitFor { it.deletion?.running == false && !it.loading }

        assertTrue(File(temporary.root, "Download/big.zip").exists())
        assertEquals(ActionResult(ActionStatus.Cancelled, 0), recorded())
    }

    @Test
    fun aCancelledSearchCanBeStartedAgain() {
        open(
            object : MediaSource by media {
                override fun largest(minBytes: Long) = flow<List<MediaFile>> { awaitCancellation() }
            },
        )
        waitFor { it.loading }
        compose.onNodeWithText("Look again").assertDoesNotExist()
        compose.runOnIdle { model.cancel() }

        compose.onNodeWithText("Look again").performScrollTo().performClick()

        waitFor { it.loading }
    }

    @Test
    fun aFileInDownloadsIsDeletedOnlyAfterConfirmingAndIsInHistory() {
        access.granted = true
        open()
        compose.onNodeWithText("Downloads and other folders").performScrollTo().performClick()
        model.threshold(1)
        waitFor { it.files.isNotEmpty() }
        compose.onNodeWithText("big.zip").performClick()
        compose.onNodeWithText("Review").performClick()
        assertEquals(0, history.entries.value.size)

        confirm("Delete 1 file")
        waitFor { it.deletion?.running == false && !it.loading }

        compose.onNodeWithText("Deleted 1 file, 10 B (reported size).").assertExists()
        assertEquals(
            ActionStatus.Done,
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
}
