package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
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

    // The fold changes on a live composition: what a card remembers and the column's scroll must survive.
    @Test
    fun cardStateAndScrollSurviveFoldingAndResizing() {
        val book = Fold(IntRect(450, 0, 450, 1000), FoldOrientation.Vertical, halfOpened = true)
        val tabletop = Fold(IntRect(0, 500, 900, 500), FoldOrientation.Horizontal, halfOpened = true)
        val flat = AdaptiveInfo.of(360.dp, 1000.dp, null)
        var info by mutableStateOf(flat)
        val cards =
            names.map<String, @Composable () -> Unit> { name ->
                {
                    var taps by remember { mutableIntStateOf(0) }
                    Button(onClick = { taps++ }, modifier = Modifier.fillMaxWidth().height(400.dp)) {
                        Text("$name $taps")
                    }
                }
            }
        compose.setContent {
            HomeLayout(cards, info) {
                var taps by remember { mutableIntStateOf(0) }
                Button(onClick = { taps++ }) { Text("Hero $taps") }
            }
        }
        compose.onNodeWithText("Hero 0").performClick()
        names.forEach { compose.onNodeWithText("$it 0").performScrollTo().performClick() }
        val scrolled =
            compose
                .onNodeWithText("Four 1")
                .fetchSemanticsNode()
                .positionInWindow.y
        val postures =
            listOf(
                AdaptiveInfo.of(900.dp, 1000.dp, book),
                flat,
                AdaptiveInfo.of(900.dp, 1000.dp, tabletop),
                flat,
                AdaptiveInfo.of(700.dp, 1000.dp, null),
                AdaptiveInfo.of(900.dp, 1000.dp, null),
                flat,
            )
        // A wider grid has less to scroll, so the position is checked for the folds, before the resizes.
        postures.forEachIndexed { step, next ->
            info = next
            names.forEach { compose.onNodeWithText("$it 1").assertExists() }
            compose.onNodeWithText("Hero 1").assertExists()
            if (next == flat && step < 4) {
                assertEquals(
                    scrolled,
                    compose
                        .onNodeWithText("Four 1")
                        .fetchSemanticsNode()
                        .positionInWindow.y,
                    1f,
                )
            }
        }
    }

    private fun bounds(): List<Rect> = names.map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInWindow }

    private fun columns() = bounds().map { it.left }.distinct().size

    @Test
    fun compactPairsTheFirstTwo() {
        show(360)
        val (one, two, three, four) = bounds()
        assertEquals(one.top, two.top)
        assertTrue(one.right < two.left)
        assertTrue(three.top > one.bottom && four.top > three.bottom)
    }

    @Test
    fun aNarrowPaneIsOneColumn() {
        val cards =
            names.map<String, @Composable () -> Unit> { name ->
                { Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(name) } }
            }
        compose.setContent {
            Box(Modifier.width(280.dp)) { HomeLayout(cards, AdaptiveInfo.of(280.dp, 1000.dp, null)) }
        }
        assertEquals(1, columns())
    }

    @Test
    fun largeTextIsOneColumn() {
        val cards =
            names.map<String, @Composable () -> Unit> { name ->
                { Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(name) } }
            }
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                HomeLayout(cards, AdaptiveInfo.of(360.dp, 1000.dp, null))
            }
        }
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

    private fun showHero(
        width: Int,
        fold: Fold? = null,
    ) {
        val cards =
            names.map<String, @Composable () -> Unit> { name ->
                { Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(name) } }
            }
        compose.setContent {
            HomeLayout(cards, AdaptiveInfo.of(width.dp, 1000.dp, fold)) {
                Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Hero") }
            }
        }
    }

    private fun hero() = compose.onNodeWithText("Hero").fetchSemanticsNode().boundsInWindow

    @Test
    fun theHeroLeadsAcrossTheWidth() {
        showHero(900)
        assertTrue(bounds().all { it.top > hero().bottom })
        assertEquals(bounds().first().left, hero().left)
        assertEquals(bounds()[2].right, hero().right, 1f)
    }

    @Test
    fun bookPutsTheHeroLeftOfTheHinge() {
        showHero(900, Fold(IntRect(450, 0, 450, 1000), FoldOrientation.Vertical, halfOpened = true))
        assertTrue(hero().right <= 434f)
        assertTrue(bounds().take(2).all { it.right <= 434f && it.top > hero().bottom })
        assertTrue(bounds().drop(2).all { it.left >= 466f })
    }

    @Test
    fun tabletopPutsTheHeroAboveTheFoldAndEveryCardBelow() {
        showHero(900, Fold(IntRect(0, 500, 900, 500), FoldOrientation.Horizontal, halfOpened = true))
        assertTrue(hero().bottom <= 484f)
        assertTrue(bounds().all { it.top >= 516f })
    }

    // The real rings, on a fold low enough for a phone's status bar (400) and much lower (330), so they are
    // drawn smaller; nothing crosses the hinge.
    @Test
    fun tabletopFitsTheRealHeroAboveAHighFold() {
        var fold by mutableStateOf(400)
        val cards = listOf<@Composable () -> Unit>({ Button(onClick = {}) { Text("One") } })
        val figures = HeroFigures(Space(128, 23), Space(8, 3), 82)
        compose.setContent {
            val bounds = Fold(IntRect(0, fold, 700, fold), FoldOrientation.Horizontal, halfOpened = true)
            PhoneTheme(dark = false) {
                HomeLayout(cards, AdaptiveInfo.of(700.dp, 840.dp, bounds), onSettings = {}) { HomeHero(figures) }
            }
        }
        listOf(400, 330).forEach {
            fold = it
            val gauge = compose.onNodeWithText("storage free").fetchSemanticsNode().boundsInWindow
            val card = compose.onNodeWithText("One").fetchSemanticsNode().boundsInWindow
            assertTrue("hero ends at ${gauge.bottom}, fold $it", gauge.bottom <= it - 15f)
            assertTrue("card starts at ${card.top}, fold $it", card.top >= it + 15f)
        }
    }

    @Test
    fun aHighFoldNeverShrinksLargeText() {
        var fold by mutableStateOf(800)
        var scale by mutableStateOf(1.3f)
        val cards = listOf<@Composable () -> Unit>({ Button(onClick = {}) { Text("One") } })
        val figures = HeroFigures(Space(128, 23), Space(8, 3), 82)
        compose.setContent {
            val bounds = Fold(IntRect(0, fold, 700, fold), FoldOrientation.Horizontal, halfOpened = true)
            CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                PhoneTheme(dark = false) {
                    HomeLayout(cards, AdaptiveInfo.of(700.dp, 840.dp, bounds)) { HomeHero(figures) }
                }
            }
        }
        listOf(1.3f, 2f).forEach {
            scale = it
            fold = 800
            val full = compose.onNodeWithText("storage free").fetchSemanticsNode().boundsInWindow
            fold = 330
            val folded = compose.onNodeWithText("storage free").fetchSemanticsNode().boundsInWindow
            assertEquals("width at font $it", full.width, folded.width, 1f)
        }
    }

    @Test
    fun tabletopKeepsTheFirstCardAboveTheFoldAndTheRestBelow() {
        show(900, Fold(IntRect(0, 500, 900, 500), FoldOrientation.Horizontal, halfOpened = true))
        val all = bounds()
        assertTrue(all.first().bottom <= 484f)
        assertTrue(all.drop(1).all { it.top >= 516f })
    }
}
