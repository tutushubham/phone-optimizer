package io.github.tutushubham.phoneoptimizer

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import io.github.tutushubham.phoneoptimizer.feature.battery.BatteryModule
import io.github.tutushubham.phoneoptimizer.feature.brightness.BrightnessModule
import io.github.tutushubham.phoneoptimizer.feature.cachehelper.CacheHelperModule
import io.github.tutushubham.phoneoptimizer.feature.memory.MemoryModule
import io.github.tutushubham.phoneoptimizer.feature.shortcuts.ShortcutsModule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real graph with every feature module uninstalled (a build without features): Home shows its empty state. */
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
class EmptyShellTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun noEntriesShowsTheEmptyState() {
        assertTrue(
            compose.activity.registry.entries
                .isEmpty(),
        )
        compose.onNodeWithText("Phone Optimizer").assertExists()
        compose.onNodeWithText("No features in this build yet.").assertExists()
        compose.onAllNodesWithText("Card ", substring = true).assertCountEquals(0)
    }
}
