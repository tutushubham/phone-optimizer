package io.github.tutushubham.phoneoptimizer

import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.phoneoptimizer.feature.brightness.BrightnessFeature
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.prefs.ThemeMode
import io.github.tutushubham.settings.License
import io.github.tutushubham.settings.helpTopics
import io.github.tutushubham.testing.FakeAccessProvider
import io.github.tutushubham.testing.InMemorySettingsRepository
import io.github.tutushubham.testing.bookFold
import io.github.tutushubham.testing.tabletopFold
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@Serializable
private data object ProbeKey : NavKey

/** A feature whose Home card tells whether the app is drawn dark and which accesses it needs. */
private class Probe(
    name: String,
    override val requiredAccess: Set<AccessId> = emptySet(),
    override val help: List<io.github.tutushubham.feature.HelpEntry> = emptyList(),
) : FeatureEntry {
    override val id = FeatureId(name)
    override val title = android.R.string.ok
    override val icon = android.R.drawable.ic_menu_info_details
    override val tier = Tier.L0
    override val distributionClass = DistributionClass.PS
    override val route: NavKey = ProbeKey

    override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) = Unit

    @Composable
    override fun HomeCard(onOpen: () -> Unit) {
        Text("Dark ${MaterialTheme.colorScheme.background.luminance() < 0.5f}", Modifier.clickable(onClick = onOpen))
    }
}

/** Settings, Help, About and the Permission manager through the app's own shell (X2 to X5, X8). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h740dp-mdpi")
// Real text measurement, so the 200% font checks measure something.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsHelpAboutTest {
    @get:org.junit.Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val feature = Probe("probe", setOf(AccessId.UsageAccess))
    private val registry = FeatureRegistry(listOf(feature))
    private val usage = FakeAccessProvider(AccessId.UsageAccess, granted = true)
    private val write = FakeAccessProvider(AccessId.WriteSettings, granted = false)
    private val access = AccessManager(listOf(write, usage))

    private fun launch(
        settings: SettingsRepository,
        stored: io.github.tutushubham.prefs.Settings =
            io.github.tutushubham.prefs
                .Settings(),
        fontScale: Float = 1f,
    ) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            PhoneOptimizerApp(registry, settings, access, stored)
        }
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    // Scrolls when the screen scrolls (Home's top bar does not).
    private fun tapButton(text: String) {
        val node = rule.onNode(hasText(text) and hasClickAction())
        // Stored settings arrive from disk: the screen has nothing until they do.
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        try {
            node.performScrollTo()
        } catch (_: AssertionError) {
            // Not inside a scrolling parent.
        }
        node.performClick()
    }

    @Test
    fun settingsReachThemeHapticsSoundAccessHelpAndAbout() {
        launch(InMemorySettingsRepository())
        tapButton("Settings")

        listOf(
            "Appearance",
            "Theme",
            "Use wallpaper colors",
            "Feedback",
            "Haptics",
            "Sound",
            "Access",
            "Permission manager",
            "Info",
            "Help",
            "About",
        ).forEach {
            rule.onNodeWithText(it).assertExists()
        }
        // Granted: the usage fake; not granted: the display settings fake.
        rule.onNodeWithText("1 of 2 on").assertExists()
    }

    @Test
    fun theChosenThemeIsStoredAndDrawsTheWholeApp() {
        val repository = SettingsRepository(context)
        launch(repository)
        rule.onNodeWithText("Dark false").assertExists()
        tapButton("Settings")
        tapButton("Theme")
        rule.onNodeWithText("Dark").performClick()

        // Read through a second repository over the same file: what a restart would read (X3).
        rule.waitUntil(5_000) { runBlocking { SettingsRepository(context).settings.first() }.themeMode == ThemeMode.Dark }
        back()
        rule.onNodeWithText("Dark true").assertExists()
    }

    @Test
    fun aStoredDarkThemeAndSwitchesAreShownFromTheFirstFrame() {
        val stored =
            io.github.tutushubham.prefs
                .Settings(themeMode = ThemeMode.Dark, haptics = false, sound = true)
        launch(InMemorySettingsRepository(stored), stored)
        rule.onNodeWithText("Dark true").assertExists()
        tapButton("Settings")
        rule.onNodeWithText("Dark").assertExists()
    }

    private fun assertSystemBarIcons(dark: Boolean) =
        rule.runOnIdle {
            val bars = WindowInsetsControllerCompat(rule.activity.window, rule.activity.window.decorView)
            // "Light bars" means dark icons, readable only on a light theme.
            assertEquals(!dark, bars.isAppearanceLightStatusBars)
            assertEquals(!dark, bars.isAppearanceLightNavigationBars)
        }

    private fun launchTheme(mode: ThemeMode) {
        val stored =
            io.github.tutushubham.prefs
                .Settings(themeMode = mode)
        // As MainActivity does: the bars start out following the system.
        rule.runOnUiThread { rule.activity.enableEdgeToEdge() }
        launch(InMemorySettingsRepository(stored), stored)
    }

    @Test
    @Config(qualifiers = "+notnight")
    fun aDarkThemeOnALightSystemHasLightSystemBarIcons() {
        launchTheme(ThemeMode.Dark)
        assertSystemBarIcons(dark = true)
    }

    @Test
    @Config(qualifiers = "+night")
    fun aLightThemeOnADarkSystemHasDarkSystemBarIcons() {
        launchTheme(ThemeMode.Light)
        assertSystemBarIcons(dark = false)
    }

    @Test
    fun theSwitchesAreStoredAndSurviveReadingAgain() {
        val repository = SettingsRepository(context)
        launch(repository)
        tapButton("Settings")
        tapButton("Haptics")
        tapButton("Sound")

        rule.waitUntil(5_000) {
            runBlocking { SettingsRepository(context).settings.first() }.let { !it.haptics && it.sound }
        }
    }

    @Test
    fun permissionManagerShowsEachStateWhatNeedsItAndFollowsTheSystemOnResume() {
        launch(InMemorySettingsRepository())
        tapButton("Settings")
        tapButton("Permission manager")

        rule.onNodeWithText("1 of 2 on").assertExists()
        rule.onNodeWithText("Used by: OK").assertExists()
        rule.onNodeWithText("No feature in this build uses it").assertExists()
        tapButton("Open usage access settings")
        assertEquals(1, usage.requests)
        tapButton("Open display settings access")
        assertEquals(1, write.requests)

        // The user turns usage access off in the system and returns.
        usage.granted = false
        write.granted = true
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        rule.waitForIdle()
        assertEquals(AccessState.Needed, access.state(AccessId.UsageAccess))
        assertEquals(AccessState.Granted, access.state(AccessId.WriteSettings))
        rule.onNodeWithText("1 of 2 on").assertExists()
        back()
        rule.onNodeWithText("1 of 2 on").assertExists()
    }

    @Test
    fun permissionManagerAtDoubleFontKeepsEveryButtonInsideTheScreen() {
        launch(InMemorySettingsRepository(), fontScale = 2f)
        tapButton("Settings")
        tapButton("Permission manager")
        val width = rule.onRoot().getUnclippedBoundsInRoot().right

        listOf("Open usage access settings", "Open display settings access").forEach {
            val button = rule.onNode(hasText(it) and hasClickAction()).performScrollTo()
            button.assertIsDisplayed()
            assertTrue(button.getUnclippedBoundsInRoot().right <= width)
        }
    }

    // The real features' own declarations, not the probe's.
    @Test
    fun permissionManagerNamesTheRealFeatureThatUsesEachAccess() {
        rule.setContent { PermissionsScreen(access, FeatureRegistry(listOf(CacheFeature(), BrightnessFeature()))) }

        listOf(CacheFeature(), BrightnessFeature()).forEach {
            rule.onNodeWithText("Used by: ${context.getString(it.title)}").assertExists()
        }
        rule.onNodeWithText("No feature in this build uses it").assertDoesNotExist()
    }

    @Test
    fun helpListsTheFeaturesAndOpensOneTopic() {
        val withHelp =
            Probe(
                "memory",
                help =
                    listOf(
                        io.github.tutushubham.feature
                            .HelpEntry(android.R.string.copy, android.R.string.selectAll),
                    ),
            )
        rule.setContent {
            PhoneOptimizerApp(
                FeatureRegistry(listOf(withHelp)),
                InMemorySettingsRepository(),
                access,
                io.github.tutushubham.prefs
                    .Settings(),
            )
        }
        tapButton("Settings")
        tapButton("Help")
        tapButton("OK")

        rule.onNodeWithText("Copy").assertExists()
        rule.onNodeWithText("Select all").assertExists()
    }

    @Test
    fun noScreenOfSettingsHelpOrAboutMentionsAds() {
        launch(InMemorySettingsRepository())
        val shown = mutableListOf<String>()

        fun collect() =
            rule.onRoot().fetchSemanticsNode().let { root ->
                fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
                    node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.forEach { shown += it.text }
                    node.children.forEach(::walk)
                }
                walk(root)
            }
        tapButton("Settings")
        collect()
        tapButton("Permission manager")
        collect()
        back()
        tapButton("About")
        collect()
        back()
        tapButton("Help")
        collect()

        assertTrue(shown.size > 10)
        shown.forEach { assertFalse("ad text: $it", Regex("(?i)\\bads?\\b|ad choices|advert|consent").containsMatchIn(it)) }
    }

    @Test
    fun aboutShowsNameVersionMakerFlavorAndTheMarkedContactPlaceholder() {
        launch(InMemorySettingsRepository())
        tapButton("Settings")
        tapButton("About")

        rule.onNodeWithText("Phone Optimizer").assertExists()
        rule.onNodeWithText("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})").assertExists()
        rule.onNodeWithText("Made by Shubham Bhattacharyya").assertExists()
        rule.onNodeWithText("Email the developer").assertExists()
        rule.onNodeWithText("NOT SET", substring = true).assertExists()
        rule.onNode(hasText("Email the developer") and hasClickAction()).assertDoesNotExist()
        assertEquals(BuildConfig.FLAVOR == "full", rule.onAllFlavorLine())
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllFlavorLine() =
        onAllNodes(hasText("Advanced tools: included")).fetchSemanticsNodes().isNotEmpty()

    // X8: the text on screen is true of this flavor's merged manifest.
    @Test
    fun theStatedPrivacyMatchesTheManifest() {
        val facts = aboutFacts(context)

        @Suppress("DEPRECATION")
        val requested =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .toList()

        assertTrue("merged manifest not read", "android.permission.PACKAGE_USAGE_STATS" in requested)
        assertTrue(facts.privacy.startsWith("No internet permission"))
        assertFalse("INTERNET is declared but About says it is not", "android.permission.INTERNET" in requested)
        assertFalse(facts.privacy.contains("ads", ignoreCase = true))
    }

    @Test
    fun theContactPlaceholderIsNotAnAddressAndARealOneIs() {
        val facts = aboutFacts(context)
        assertTrue(ReleaseGate.isPlaceholder(facts.contactValue))
        assertTrue(ReleaseGate.isPlaceholder(" "))
        assertNull(mailtoUri(facts.contactValue))
        assertEquals("mailto:someone@example.org", mailtoUri("someone@example.org"))
        assertNull(mailtoUri("not an address@"))
    }

    @Test
    @Config(qualifiers = "w800dp-h640dp-mdpi")
    fun aboutKeepsTheOpenLicenseAndScrollAcrossLiveFoldsAndUnfolds() {
        val licence = List(80) { "Line $it" }.joinToString("\n")
        val facts = aboutFacts(context).copy(licenses = listOf(License("Long library", licence)))
        val flat = AdaptiveInfo.of(800.dp, 640.dp, null)
        var adaptive by mutableStateOf(flat)
        rule.setContent { AboutRoute(facts, adaptive) }

        rule.onNodeWithText("Long library").performScrollTo().performClick()
        // Down in the licence, so that "not back at the top" is something to see.
        rule.onNodeWithText(licence).performScrollTo()
        listOf(
            AdaptiveInfo.of(800.dp, 640.dp, bookFold(800, 640)),
            AdaptiveInfo.of(800.dp, 640.dp, tabletopFold(800, 640)),
            flat,
        ).forEach {
            adaptive = it
            rule.waitForIdle()
            try {
                rule.onNodeWithText(licence).assertExists()
                rule.onNodeWithText(facts.privacy).assertIsNotDisplayed()
            } catch (e: AssertionError) {
                throw AssertionError("after ${it.posture}: ${e.message}", e)
            }
        }
    }
}
