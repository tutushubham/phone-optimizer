package io.github.tutushubham.phoneoptimizer.feature.memory

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MemoryHomeCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun oneClickableNodeShowsTheScreensFiguresOrSaysNotReported() {
        var figures: MemoryFigures? by mutableStateOf(MemoryFigures(7_400_000_000, 2_900_000_000, false))
        var opened = 0
        compose.setContent { MaterialTheme { MemoryHomeCard(figures) { opened++ } } }
        compose
            .onNode(hasClickAction())
            .assert(hasText("Memory"))
            .assert(hasText("2.9 GB"))
            .assert(hasText("available of 7.4 GB (reported)"))
            .performClick()
        assertEquals(1, opened)
        figures = null
        compose.onNode(hasClickAction()).assert(hasText("Not reported by this phone"))
    }

    // One reading is not a trend; two draw the line, which says its range.
    @Test
    fun theLineShowsOnlyWithTwoReadingsAndSaysItsRange() {
        var seen by mutableStateOf<List<Float?>>(listOf(2_900_000_000f))
        compose.setContent {
            MaterialTheme { MemoryHomeCard(MemoryFigures(7_400_000_000, 2_900_000_000, false), seen) {} }
        }
        compose.onNodeWithText("Since you opened the app", useUnmergedTree = true).assertDoesNotExist()
        seen = listOf(2_000_000_000f, 3_000_000_000f, 2_900_000_000f)
        compose
            .onNodeWithContentDescription("between 2.0 GB and 3.0 GB, now 2.9 GB", substring = true, useUnmergedTree = true)
            .assertExists()
    }
}
