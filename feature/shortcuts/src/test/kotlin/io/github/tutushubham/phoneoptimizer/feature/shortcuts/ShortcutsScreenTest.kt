package io.github.tutushubham.phoneoptimizer.feature.shortcuts

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.SystemScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShortcutsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun row(headline: String) = compose.onNode(hasText(headline) and hasClickAction())

    @Test
    fun missingScreenShowsFallbackAndDisablesOnlyThatRow() {
        val opened = mutableListOf<SystemScreen>()
        compose.setContent {
            ShortcutsScreen(saver = null, open = { screen ->
                opened += screen
                screen != SystemScreen.BatterySaver
            }, wide = false)
        }
        compose.onNodeWithText("Not available on this phone").assertDoesNotExist()
        row("Battery saver").performClick()
        compose.onNodeWithText("Not available on this phone").assertExists()
        row("Battery saver").assertIsNotEnabled()
        row("Display settings").performClick()
        row("Display settings").assertIsEnabled()
        assertEquals(listOf(SystemScreen.BatterySaver, SystemScreen.Display), opened)
    }

    @Test
    fun everyRowOpensItsOwnScreen() {
        val opened = mutableListOf<SystemScreen>()
        compose.setContent {
            ShortcutsScreen(saver = null, open = {
                opened += it
                true
            }, wide = true)
        }
        listOf("Display settings", "Battery saver", "All apps", "App battery usage").forEach { row(it).performClick() }
        assertEquals(Shortcut.entries.map { it.screen }, opened)
        compose.onNodeWithText("Not available on this phone").assertDoesNotExist()
    }

    @Test
    fun saverStateIsShownOnlyWhenRead() {
        val saver = mutableStateOf<SaverState?>(null)
        compose.setContent { ShortcutsScreen(saver = saver.value, open = { true }, wide = false) }
        compose.onNodeWithText("On").assertDoesNotExist()
        compose.onNodeWithText("Off").assertDoesNotExist()
        saver.value = SaverState.On
        compose.onNodeWithText("On").assertExists()
        saver.value = SaverState.Off
        compose.onNodeWithText("Off").assertExists()
        compose.onNodeWithText("On").assertDoesNotExist()
    }

    @Test
    fun saverStateMapsTheReading() {
        assertNull(saverState(null))
        assertEquals(SaverState.On, saverState(status(powerSaveOn = true)))
        assertEquals(SaverState.Off, saverState(status(powerSaveOn = false)))
    }

    private fun status(powerSaveOn: Boolean) = BatteryStatus(null, null, null, null, null, null, null, null, powerSaveOn = powerSaveOn)
}
