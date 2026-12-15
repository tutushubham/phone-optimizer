package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import android.app.usage.StorageStats
import android.app.usage.StorageStatsManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.os.Process
import android.os.storage.StorageManager
import android.text.format.Formatter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

private class Access(
    initial: AccessState,
    private val opens: Boolean = false,
) : AccessProvider {
    var requests = 0
    override val id = AccessId.UsageAccess
    override val state = MutableStateFlow(initial)

    override fun refresh() = Unit

    override fun request(): Boolean {
        requests++
        return opens
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class CacheHelperScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var apps =
        listOf(
            AppRow("a", "Alpha", system = false, cacheBytes = 1_000_000),
            AppRow("b", "Beta", system = false, cacheBytes = 2_000_000),
        )
    private val opened = mutableListOf<String>()

    private fun route(access: AccessState) = route(Access(access))

    private fun route(access: Access) =
        StateRestorationTester(compose).also {
            it.setContent {
                CacheHelperRoute(
                    access = access,
                    load = { _, sizes -> if (sizes) apps else apps.map { app -> app.copy(cacheBytes = null) } },
                    open = { _, packageName -> opened.add(packageName) },
                )
            }
        }

    private fun text(text: String) = compose.onNodeWithText(text, substring = true)

    /** One launchable app with a reported size, read through the route's own `load`. */
    private fun defaultLoad(access: AccessState) {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val activity = ComponentName("com.example.app", "com.example.app.Main")
        val packages = shadowOf(context.packageManager)
        packages.addActivityIfNotPresent(activity)
        packages.addIntentFilterForActivity(
            activity,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
        )
        val stats = ReflectionHelpers.callConstructor(StorageStats::class.java)
        ReflectionHelpers.setField(stats, "cacheBytes", 5_000_000L)
        shadowOf(context.getSystemService(StorageStatsManager::class.java))
            .addStorageStats(StorageManager.UUID_DEFAULT, "com.example.app", Process.myUserHandle(), stats)
        compose.setContent { CacheHelperRoute(access = Access(access)) }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("com.example", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theRouteReadsSizesWithUsageAccess() {
        defaultLoad(AccessState.Granted)
        text("(reported)").assertExists()
    }

    @Test
    fun theRouteReadsNoSizesWithoutUsageAccess() {
        defaultLoad(AccessState.Needed)
        text("(reported)").assertDoesNotExist()
    }

    @Test
    fun theScreenHidesSizesItWasGivenUnlessAccessIsGranted() {
        var sizes by mutableStateOf(Sizes.Needed)
        compose.setContent { CacheHelperScreen(apps, CacheHelperState(), sizes, CacheHelperActions()) }
        listOf(Sizes.Needed, Sizes.Unavailable).forEach {
            sizes = it
            compose.waitForIdle()
            text("(reported)").assertDoesNotExist()
            compose.onNodeWithText("Size").assertDoesNotExist()
        }
        sizes = Sizes.Granted
        compose.waitForIdle()
        compose.onAllNodesWithText("(reported)", substring = true).assertCountEquals(2)
    }

    @Test
    fun aFinishedQueueShowsTheSizeFromTheStartAndTheSizeNow() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val restoration = route(AccessState.Granted)
        compose.onNodeWithText("Alpha").performClick()
        text("Start guided clearing").performClick()

        apps = apps.map { it.copy(cacheBytes = 3_000) }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Next").performClick()

        val before = Formatter.formatShortFileSize(context, 1_000_000)
        val now = Formatter.formatShortFileSize(context, 3_000)
        text("Alpha: $before before, $now now (measured)").assertExists()
    }

    @Test
    fun withoutUsageAccessThereAreNoSizesAndNoSizeSort() {
        route(AccessState.Needed)
        text("Sizes need usage access").assertExists()
        text("(reported)").assertDoesNotExist()
        compose.onNodeWithText("Size").assertDoesNotExist()
    }

    @Test
    fun allowDisclosesFirstAndDecliningKeepsTheQueueWithoutSizes() {
        val access = Access(AccessState.Needed, opens = true)
        route(access)
        compose.onNodeWithText("Allow").performClick()
        text("asks for \"Usage access\"").assertExists()
        assertEquals(0, access.requests)

        compose.onNodeWithText("Not now").performClick()

        assertEquals(0, access.requests)
        text("asks for \"Usage access\"").assertDoesNotExist()
        text("could not be opened").assertDoesNotExist()
        text("Sizes need usage access").assertExists()
        text("(reported)").assertDoesNotExist()
        compose.onNodeWithText("Alpha").performClick()
        text("Start guided clearing").performClick()
        text("App 1 of 1: Alpha").assertExists()
        assertEquals(listOf("a"), opened)
    }

    @Test
    fun acceptingTheDisclosureRequestsTheAccessOnce() {
        val access = Access(AccessState.Needed, opens = true)
        route(access)
        compose.onNodeWithText("Allow").performClick()
        compose.onNodeWithText("Continue").performClick()
        assertEquals(1, access.requests)
        text("could not be opened").assertDoesNotExist()
    }

    @Test
    fun aSettingsScreenThatCannotOpenIsReported() {
        route(Access(AccessState.Needed, opens = false))
        compose.onNodeWithText("Allow").performClick()
        compose.onNodeWithText("Continue").performClick()
        text("could not be opened").assertExists()
    }

    @Test
    fun withUsageAccessRowsShowReportedSizesAndSort() {
        route(AccessState.Granted)
        text("Sizes need usage access").assertDoesNotExist()
        compose.onNodeWithText("Size").assertExists()
        // The toggling node is the one that carries the app's name and size.
        compose.onNodeWithText("Alpha").assertHasClickAction().assertIsOff()
        compose.onNodeWithText("Alpha").performClick().assertIsOn()
    }

    @Test
    fun queueOpensInTickOrderSkipsGoesBackAndSurvivesRecreation() {
        val restoration = route(AccessState.Needed)
        text("Start guided clearing").assertIsNotEnabled()
        compose.onNodeWithText("Beta").performClick()
        compose.onNodeWithText("Alpha").performClick()
        text("Start guided clearing").assertIsEnabled().performClick()
        text("App 1 of 2: Beta").assertExists()

        compose.onNodeWithText("Skip").performClick()
        text("App 2 of 2: Alpha").assertExists()
        assertEquals(listOf("b"), opened)

        restoration.emulateSavedInstanceStateRestore()
        text("App 2 of 2: Alpha").assertExists()
        compose.onNodeWithText("Previous").performClick()
        text("App 1 of 2: Beta").assertExists()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Next").performClick()

        assertEquals(listOf("b", "a"), opened)
        text("Opened 2 of 2.").assertExists()
        text("(measured)").assertDoesNotExist()
        text("Back to the list").performClick()
        compose.onNodeWithText("Alpha").assertIsOn()
    }
}
