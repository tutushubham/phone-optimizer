package io.github.tutushubham.phoneoptimizer

import androidx.activity.ComponentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.prefs.ThemeMode
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.testing.InMemorySettingsRepository
import io.github.tutushubham.testing.bookFold
import io.github.tutushubham.testing.tabletopFold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

private fun entry(
    feature: String,
    status: ActionStatus,
    count: Int,
    at: String = "2026-12-10T12:00:00Z",
    measured: Long? = null,
) = HistoryEntry(
    FeatureId(feature),
    Instant.parse(at),
    ActionResult(status, count, measured?.let { Measurement(it, Source.Measured, Instant.parse(at)) }),
)

private class FakeHistory(
    initial: List<HistoryEntry>,
) : HistoryStore {
    override val entries = MutableStateFlow(initial)

    override suspend fun add(entry: HistoryEntry) {
        entries.value = listOf(entry) + entries.value
    }

    var clears = 0
    var broken = false

    override suspend fun clear() {
        clears++
        if (broken) throw java.io.IOException("full")
        entries.value = emptyList()
    }
}

/** X10, docs/screens/history.md. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h740dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HistoryTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    // FakeFeature's title is "<Untitled>" for both; "alpha" and "beta" are the features in this build.
    private val registry = FeatureRegistry(listOf(FakeFeature("alpha"), FakeFeature("beta")))
    private val title get() = rule.activity.getString(android.R.string.untitled)

    private val entries =
        listOf(
            entry("alpha", ActionStatus.Done, 1, "2026-12-12T12:00:00Z", measured = 20_967_424),
            entry("alpha", ActionStatus.Interrupted, 3),
            entry("gone", ActionStatus.Undone, 2, "2026-12-09T12:00:00Z"),
        )

    private fun app(history: HistoryStore) =
        rule.setContent {
            PhoneOptimizerApp(registry, InMemorySettingsRepository(), AccessManager(emptyList()), Settings(), history = history)
        }

    private fun tap(text: String) = rule.onNode(hasText(text, substring = true) and hasClickAction()).performClick()

    private fun chips() = rule.onAllNodes(hasText(title) and hasClickAction()).fetchSemanticsNodes().size

    @Test
    fun settingsOpenTheLogWhichSaysWhenItIsEmpty() {
        app(FakeHistory(emptyList()))
        rule.onNodeWithText("Latest action").assertDoesNotExist()
        tap("Settings")
        rule.onNodeWithText("History").performScrollTo().performClick()
        rule.onNodeWithText("Nothing here yet. Actions that change things appear here.").assertExists()
    }

    @Test
    fun homeShowsTheNewestEntryOnlyOnceThereIsOneAndOpensTheLog() {
        val history = FakeHistory(emptyList())
        app(history)
        rule.onNodeWithText("Latest action").assertDoesNotExist()
        history.entries.value = entries
        rule.onNodeWithText("1 item, 21.0 MB (measured)").assertExists()
        rule.onNodeWithText("Interrupted: 3 items").assertDoesNotExist()
        tap("Latest action")
        rule.onNodeWithText("latest 200 entries of the last 90 days", substring = true).assertExists()
        rule.onNodeWithText("Interrupted: 3 items").assertExists()
    }

    @Test
    fun aReportedSizeIsNotCalledMeasured() {
        val at = Instant.parse("2026-12-10T12:00:00Z")
        val reported = ActionResult(ActionStatus.Done, 1, Measurement(21_000_000, Source.Reported, at))
        rule.setContent { HistoryContent(listOf(HistoryEntry(FeatureId("large-files"), at, reported)), registry) }
        rule.onNodeWithText("1 item, 21.0 MB (reported)").assertExists()
    }

    @Test
    fun eachStateIsSaidAndAnEntryOfAnAbsentFeatureIsStillListed() {
        rule.setContent { HistoryContent(entries, registry) }
        rule.onNodeWithText("1 item, 21.0 MB (measured)").assertExists()
        rule.onNodeWithText("Interrupted: 3 items").assertExists()
        rule.onNodeWithText("Restored").assertExists()
        rule.onNodeWithText("Other action").assertExists()
    }

    @Test
    fun anUnverifiedEntryDoesNotClaimAnExactCount() {
        rule.setContent { HistoryContent(listOf(entry("alpha", ActionStatus.Unverified, 2)), registry) }
        rule.onNodeWithText("Not verified: at least 2 items").assertExists()
    }

    // #119: a count of 0 means the action cannot say how many; it is never printed.
    @Test
    fun anEntryWithoutACountShowsNoCount() {
        val uncounted =
            listOf(
                entry("alpha", ActionStatus.Done, 0, "2026-12-10T12:00:00Z", 4_000_000),
                entry("alpha", ActionStatus.Done, 0, "2026-12-10T11:00:00Z"),
                entry("alpha", ActionStatus.Unverified, 0, "2026-12-10T10:00:00Z"),
            )
        rule.setContent { HistoryContent(uncounted, registry) }
        rule.onNodeWithText("4.0 MB (measured)").assertExists()
        rule.onNodeWithText("No measurable change").assertExists()
        rule.onNodeWithText("Not verified").assertExists()
        rule.onNodeWithText("0 items", substring = true).assertDoesNotExist()
        rule.onNodeWithText("4.0 MB (measured)").performClick()
        rule.onNodeWithText("Status: Done").assertExists()
        rule.onNodeWithText("0 items", substring = true).assertDoesNotExist()
    }

    @Test
    fun chipsAreOnlyForPresentFeaturesWithEntriesAndFilter() {
        rule.setContent { HistoryContent(entries, registry) }
        // "beta" has no entry and "gone" is not in the build: All and alpha's chip, plus alpha's two rows.
        assert(chips() == 3) { "${chips()}" }
        rule.onAllNodes(hasText(title) and hasClickAction())[0].performClick().assertIsSelected()
        rule.onNodeWithText("Restored").assertDoesNotExist()
        rule.onNodeWithText("Interrupted: 3 items").assertExists()
        tap("All")
        rule.onNodeWithText("Restored").assertExists()
    }

    @Test
    fun theOpenEntryAndTheFilterSurviveProcessDeath() {
        val tester = StateRestorationTester(rule)
        tester.setContent { HistoryContent(entries, registry) }
        rule.onAllNodes(hasText(title) and hasClickAction())[0].performClick()
        tap("Interrupted: 3 items")
        rule.onNodeWithText("Status: Interrupted").assertExists()
        tester.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Status: Interrupted").assertExists()
        tap("Back to the list")
        rule.onNodeWithText("Restored").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w800dp-h640dp-mdpi")
    fun theOpenEntrySurvivesLiveFoldsAndUnfolds() {
        val flat = AdaptiveInfo.of(800.dp, 640.dp, null)
        var info by mutableStateOf(flat)
        rule.setContent { HistoryContent(entries, registry, info) }
        rule.onNodeWithText("Choose an entry to see its details.").assertExists()
        tap("Interrupted: 3 items")
        listOf(
            AdaptiveInfo.of(800.dp, 640.dp, bookFold(800, 640)),
            AdaptiveInfo.of(800.dp, 640.dp, tabletopFold(800, 640)),
            AdaptiveInfo.of(360.dp, 640.dp, null),
            flat,
        ).forEach {
            info = it
            rule.onNodeWithText("Status: Interrupted").assertExists()
        }
    }

    @Test
    fun cardStateSurvivesTheLatestActionCardArriving() {
        var cards by mutableStateOf<List<@Composable () -> Unit>>(listOf({ Counter() }))
        rule.setContent { HomeLayout(cards, AdaptiveInfo.of(360.dp, 740.dp, null)) }
        rule.onNodeWithText("Taps 0").performClick()
        cards = cards + @Composable { Text("Added") }
        rule.onNodeWithText("Added").assertExists()
        rule.onNodeWithText("Taps 1").assertExists()
    }

    @Composable
    private fun Counter() {
        var taps by remember { mutableIntStateOf(0) }
        Button(onClick = { taps++ }) { Text("Taps $taps") }
    }

    private fun askToClear() {
        tap("Settings")
        rule.onNodeWithText("Clear history").performScrollTo().performClick()
    }

    @Test
    fun nothingIsClearedUntilConfirmedAndTheQuestionSurvivesRecreation() {
        val history = FakeHistory(entries)
        val tester = StateRestorationTester(rule)
        tester.setContent {
            PhoneOptimizerApp(registry, InMemorySettingsRepository(), AccessManager(emptyList()), Settings(), history = history)
        }
        askToClear()
        rule.onNodeWithText("Clear history?").assertExists()
        assert(history.clears == 0)
        tester.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Clear history?").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.onNodeWithText("Clear history?").assertDoesNotExist()
        rule.onNodeWithText("3 entries").assertExists()
        assert(history.clears == 0)

        rule.onNodeWithText("Clear history").performClick()
        rule.onNodeWithText("Clear").performClick()
        rule.onNodeWithText("Nothing to clear").assertExists()
        assert(history.clears == 1 && history.entries.value.isEmpty())
        // Nothing left: the row asks no more.
        rule.onNodeWithText("Clear history").performClick()
        rule.onNodeWithText("Clear history?").assertDoesNotExist()
    }

    @Test
    fun aClearThatFailsIsSaidAndKeepsTheLog() {
        val history = FakeHistory(entries).apply { broken = true }
        app(history)
        askToClear()
        rule.onNodeWithText("Clear").performClick()
        rule.onNodeWithText("History could not be cleared.").assertExists()
        rule.onNodeWithText("3 entries").assertExists()
    }

    // The real store: the log goes, the app's settings stay.
    @Test
    fun clearingTheStoredLogLeavesTheStoredSettings() {
        val context = rule.activity.applicationContext
        val history = HistoryStore(context)
        val settings = SettingsRepository(context)
        runBlocking {
            settings.setThemeMode(ThemeMode.Dark)
            history.add(entry("alpha", ActionStatus.Done, 1, Instant.now().toString()))
        }
        rule.setContent {
            PhoneOptimizerApp(registry, settings, AccessManager(emptyList()), Settings(), history = history)
        }
        tap("Settings")
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("1 entry", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Clear history").performScrollTo().performClick()
        rule.onNodeWithText("Clear").performClick()
        rule.waitUntil(5_000) { runBlocking { HistoryStore(context).entries.first() }.isEmpty() }
        runBlocking { assert(SettingsRepository(context).settings.first().themeMode == ThemeMode.Dark) }
        // The settings file is shared by the whole test run.
        runBlocking { settings.setThemeMode(ThemeMode.System) }
    }

    private fun lastDetailLineIsReachable(info: AdaptiveInfo) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                HistoryContent(entries, registry, info)
            }
        }
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("1 item, 21.0 MB (measured)"))
        tap("1 item, 21.0 MB (measured)")
        rule.onNodeWithText("21.0 MB (measured)").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h240dp-mdpi")
    fun theDetailScrollsAtDoubleFontInAShortWindow() = lastDetailLineIsReachable(AdaptiveInfo.of(360.dp, 240.dp, null))

    @Test
    @Config(qualifiers = "w800dp-h240dp-mdpi")
    fun theDetailPaneScrollsAtDoubleFontInAShortWindow() = lastDetailLineIsReachable(AdaptiveInfo.of(800.dp, 240.dp, null))
}
