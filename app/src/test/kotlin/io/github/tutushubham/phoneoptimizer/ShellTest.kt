package io.github.tutushubham.phoneoptimizer

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.phoneoptimizer.feature.battery.BatteryModule
import io.github.tutushubham.phoneoptimizer.feature.brightness.BrightnessModule
import io.github.tutushubham.phoneoptimizer.feature.cachehelper.CacheHelperModule
import io.github.tutushubham.phoneoptimizer.feature.memory.MemoryModule
import io.github.tutushubham.phoneoptimizer.feature.shortcuts.ShortcutsModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The shell through MainActivity and the real Hilt graph, with features contributed to the Hilt set. */
@HiltAndroidTest
@UninstallModules(
    ShortcutsModule::class,
    MemoryModule::class,
    BatteryModule::class,
    CacheHelperModule::class,
    BrightnessModule::class,
    FlavorFeatureModule::class,
    LargeFilesFeatureModule::class,
)
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class ShellTest {
    // Installed only for this test class: two features, contributed out of their home order.
    @Module
    @InstallIn(SingletonComponent::class)
    object FakeFeatures {
        @Provides
        @IntoSet
        fun second(): FeatureEntry = FakeFeature("Memory", order = 1)

        @Provides
        @IntoSet
        fun first(): FeatureEntry = FakeFeature("Battery", order = 2)
    }

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun homeShowsExactlyTheRegistryEntriesInOrder() {
        assertEquals(
            listOf("Memory", "Battery"),
            compose.activity.registry.entries
                .map { it.id.value },
        )
        compose.onAllNodesWithText("Card ", substring = true).assertCountEquals(2)
        val top = { text: String ->
            compose
                .onNodeWithText(text)
                .fetchSemanticsNode()
                .boundsInRoot.top
        }
        assertTrue(top("Card Memory") < top("Card Battery"))
        compose.onAllNodesWithText("No features in this build yet.").assertCountEquals(0)
    }

    @Test
    fun eachEntryOpensItsScreenAndBackReturnsHome() {
        for (name in listOf("Battery", "Memory")) {
            compose.onNodeWithText("Card $name").performClick()
            compose.onNodeWithText("Screen of $name").assertExists()
            compose.onAllNodesWithText("Card ", substring = true).assertCountEquals(0)
            back()
            compose.onNodeWithText("Card $name").assertExists()
            compose.onAllNodesWithText("Screen of $name").assertCountEquals(0)
        }
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun poppingAScreenClearsItsViewModel() {
        compose.onNodeWithText("Card Memory").performClick()
        compose.onNodeWithText("Open Memory detail").performClick()
        compose.waitForIdle()
        val cleared = DetailViewModel.cleared
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertEquals("rotation must keep the ViewModel", cleared, DetailViewModel.cleared)
        back()
        compose.onNodeWithText("Screen of Memory").assertExists()
        assertEquals(cleared + 1, DetailViewModel.cleared)
    }

    @Test
    fun backStackSurvivesRecreationAndBackAtHomeLeavesTheApp() {
        compose.onNodeWithText("Card Memory").performClick()
        compose.onNodeWithText("Open Memory detail").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Detail of Memory").assertExists()
        back()
        compose.onNodeWithText("Screen of Memory").assertExists()
        back()
        compose.onNodeWithText("Card Memory").assertExists()
        assertFalse(compose.activity.isFinishing)
        back()
        assertTrue(compose.activity.isFinishing)
    }
}
