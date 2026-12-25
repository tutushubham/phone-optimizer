package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val GB = 1_000_000_000L

/** The rings draw only what was reported, and the app palette stays readable on its gradient. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class HomeHeroTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(
        figures: HeroFigures,
        fontScale: Float = 1f,
    ) {
        compose.setContent {
            PhoneTheme(dark = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Column(Modifier.verticalScroll(rememberScrollState())) { HomeHero(figures) }
                }
            }
        }
    }

    private val full = HeroFigures(Space(128 * GB, 23 * GB), Space(8 * GB, 3 * GB), 82)

    @Test
    fun theRingsAreOneStopThatSaysTheFreeStorageAndEachShare() {
        show(full)
        val gauge = compose.onNodeWithText("storage free")
        listOf("23 GB", "Storage 82% used", "Memory 62% used", "Battery 82%").forEach {
            gauge.assert(hasText(it, substring = true))
        }
    }

    @Test
    fun aValueThePhoneDoesNotReportSaysSoAndIsNotZero() {
        show(HeroFigures(null, null, null))
        val gauge = compose.onNodeWithText("storage free")
        listOf("Storage Not reported", "Memory Not reported", "Battery Not reported").forEach {
            gauge.assert(hasText(it, substring = true))
        }
        compose.onAllNodesWithText("0%", substring = true).assertCountEquals(0)
    }

    @Test
    fun atDoubleFontEveryRowCanBeReached() {
        show(full, fontScale = 2f)
        compose.onNodeWithText("Battery").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("82%").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun impossibleSpaceIsNotASpace() {
        assertNull(space(0, 0))
        assertNull(space(10, 11))
        assertNull(space(null, 1))
        assertEquals(1f, space(10, 0)!!.usedFraction)
    }

    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    // A2: text 4.5:1, on the plain background, on the gradient's top and on tiles; rings and marks 3:1.
    @Test
    fun theAppPaletteKeepsItsContrast() {
        listOf(LightPalette to LightGradient, DarkPalette to DarkGradient).forEach { (scheme, gradient) ->
            val grounds = listOf(gradient.top, gradient.bottom, scheme.surfaceContainerLow, scheme.surfaceContainerHighest)
            grounds.forEach { ground ->
                listOf(scheme.onBackground, scheme.onSurface, scheme.onSurfaceVariant).forEach {
                    assertTrue("$it on $ground ${contrast(it, ground)}", contrast(it, ground) >= 4.5f)
                }
            }
            listOf(gradient.top, gradient.bottom).forEach { ground ->
                listOf(scheme.primary, scheme.secondary, scheme.tertiary).forEach {
                    assertTrue("$it on $ground ${contrast(it, ground)}", contrast(it, ground) >= 3f)
                }
                assertTrue(contrast(scheme.primary, ground) >= 4.5f)
            }
            listOf(
                scheme.onPrimary to scheme.primary,
                scheme.onPrimaryContainer to scheme.primaryContainer,
                scheme.onSecondaryContainer to scheme.secondaryContainer,
                scheme.onTertiaryContainer to scheme.tertiaryContainer,
            ).forEach { (on, color) -> assertTrue("$on on $color ${contrast(on, color)}", contrast(on, color) >= 4.5f) }
        }
    }

    @Test
    fun wallpaperColorsReplaceTheAppPaletteOnlyWhenChosen() {
        var own = Color.Unspecified
        var wallpaper = Color.Unspecified
        compose.setContent {
            PhoneTheme(dark = false) { own = MaterialTheme.colorScheme.primary }
            PhoneTheme(dark = false, wallpaperColors = true) { wallpaper = MaterialTheme.colorScheme.primary }
        }
        compose.waitForIdle()
        assertEquals(LightPalette.primary, own)
        assertNotEquals(LightPalette.primary, wallpaper)
    }
}
