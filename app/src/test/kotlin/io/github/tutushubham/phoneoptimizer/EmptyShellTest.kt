package io.github.tutushubham.phoneoptimizer

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real graph with no feature contributed, as in today's build: Home shows its empty state. */
@HiltAndroidTest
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
