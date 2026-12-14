package io.github.tutushubham.phoneoptimizer.feature.shortcuts

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.tutushubham.device.SystemScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShortcutsHomeCardTest {
    @get:Rule
    val compose = createComposeRule()

    private val asked = mutableListOf<SystemScreen>()
    private var opened = 0

    private fun show(available: (SystemScreen) -> Boolean) {
        val open = { screen: SystemScreen ->
            asked += screen
            available(screen)
        }
        compose.setContent { MaterialTheme { ShortcutsHomeCard(open = open, onOpen = { opened++ }) } }
    }

    @Test
    fun eachButtonIsItsOwnTargetAndTheTitleOpensTheFeature() {
        show { true }
        listOf("Display", "Battery saver", "All apps", "App battery").forEach {
            compose.onNodeWithText(it).performClick()
        }
        val expected =
            listOf(
                SystemScreen.Display,
                SystemScreen.BatterySaver,
                SystemScreen.AllApps,
                SystemScreen.BatteryOptimization,
            )
        assertEquals(expected, asked)
        assertEquals("a button must not also open the feature", 0, opened)
        compose.onNodeWithText("Shortcuts").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun aMissingSystemScreenIsSaidOnItsButton() {
        show { it != SystemScreen.AllApps }
        compose.onNodeWithText("All apps").performClick()
        compose.onNodeWithText("Not available on this phone").assertExists()
        compose.onNodeWithText("All apps").assertIsNotEnabled()
    }
}
