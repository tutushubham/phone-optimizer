package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.Fold
import io.github.tutushubham.designsystem.FoldOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Column counts by width and no control in a fold's safe zone (FD1, FD4). mdpi: one pixel is one dp. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w900dp-h1000dp-mdpi")
class HomeLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    private val names = listOf("One", "Two", "Three", "Four")

    private fun show(
        width: Int,
        fold: Fold? = null,
    ) {
        val cards =
            names.map<String, @Composable () -> Unit> { name ->
                { Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(name) } }
            }
        compose.setContent { HomeLayout(cards, AdaptiveInfo.of(width.dp, 1000.dp, fold)) }
    }

    private fun bounds(): List<Rect> = names.map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInWindow }

    private fun columns() = bounds().map { it.left }.distinct().size

    @Test
    fun compactIsOneColumn() {
        show(360)
        assertEquals(1, columns())
    }

    @Test
    fun mediumPairsTheFirstTwoAndGivesTheRestTheWidth() {
        show(700)
        val (one, two, three, four) = bounds()
        assertEquals(one.top, two.top)
        assertTrue(one.right < two.left)
        assertTrue(three.top > one.bottom && four.top > three.bottom)
        assertEquals(one.left, three.left)
        assertEquals(two.right, three.right)
    }

    @Test
    fun expandedIsThreeColumns() {
        show(900)
        assertEquals(3, columns())
        assertEquals(bounds()[0].width, bounds()[3].width, 1f)
    }

    @Test
    fun bookKeepsCardsOutOfTheHinge() {
        show(900, Fold(IntRect(450, 0, 450, 1000), FoldOrientation.Vertical, halfOpened = true))
        val (one, two, three, four) = bounds()
        assertTrue(one.right <= 434f && two.right <= 434f)
        assertTrue(three.left >= 466f && four.left >= 466f)
    }

    @Test
    fun tabletopKeepsTheFirstCardAboveTheFoldAndTheRestBelow() {
        show(900, Fold(IntRect(0, 500, 900, 500), FoldOrientation.Horizontal, halfOpened = true))
        val all = bounds()
        assertTrue(all.first().bottom <= 484f)
        assertTrue(all.drop(1).all { it.top >= 516f })
    }
}
