package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.testing.bookFold
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TEMP = "Temp and log files (.tmp, .log)"

/** The storage map over the same findings and selection as the list. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-mdpi")
// Real text sizes decide what a tile can hold.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JunkMapTest {
    @get:Rule
    val compose = createComposeRule()

    private val temp = Finding("/s/Download/a.tmp", Category.TempAndLog, 40_000_000, 0)
    private val apk = Finding("/s/Download/b.apk", Category.Installers, 20_000_000, 0)
    private var state by mutableStateOf(
        JunkState(AccessState.Granted, phase = Phase.Results, scanned = ScanScope.AllFiles, findings = listOf(temp, apk)),
    )
    private val actions = JunkScanActions(onSelect = { state = state.copy(selected = it) })

    private fun node(text: String) = compose.onNode(hasText(text) and hasClickAction())

    private fun back() = compose.onNodeWithContentDescription("Back")

    @Test
    fun theMapShowsGroupsAndAFileTickedThereStaysTickedInTheList() {
        compose.setContent { JunkScanScreen(state, actions) }
        compose.onNodeWithText("Not searched:", substring = true).assertExists()
        compose.onNodeWithText("/s/Download/a.tmp").assertDoesNotExist()

        node(TEMP).performClick()
        back().assertIsDisplayed()
        node("a.tmp").performClick().assertIsOn()
        assertEquals(setOf(temp.key), state.selected)
        compose.onNodeWithText("Selected 1,", substring = true).assertExists()

        node("Show as list").performClick()
        node("/s/Download/a.tmp").assertIsOn()
        node("Show as map").performClick()
        // Still zoomed in.
        node("a.tmp").assertIsOn()
        back().performClick()
        node(TEMP).assertExists()
    }

    @Test
    fun theZoomOutlastsAFold() {
        var info by mutableStateOf(AdaptiveInfo.of(800.dp, 640.dp, null))
        compose.setContent { JunkScanScreen(state, actions, info = info) }
        node(TEMP).performClick()
        info = AdaptiveInfo.of(800.dp, 640.dp, bookFold(800, 640))
        back().assertExists()
    }

    @Test
    fun aNewScanOpensAtTheTopOfTheMap() {
        compose.setContent { JunkScanScreen(state, actions) }
        node(TEMP).performClick()
        val results = state
        state = state.copy(phase = Phase.Scanning, findings = emptyList())
        compose.waitForIdle()
        state = results
        back().assertDoesNotExist()
    }

    @Test
    fun largeTextGetsTheListAndNoSwitch() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                JunkScanScreen(state, actions)
            }
        }
        compose.onNodeWithText("Show as list").assertDoesNotExist()
        compose.onNodeWithText("Show as map").assertDoesNotExist()
        node("/s/Download/a.tmp").assertExists()
    }
}
