package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class Access(
    initial: AccessState,
) : AccessProvider {
    override val id = AccessId.UsageAccess
    override val state = MutableStateFlow(initial)

    override fun refresh() = Unit

    override fun request() = false
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class CacheHelperScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val apps =
        listOf(
            AppRow("a", "Alpha", system = false, cacheBytes = 1_000_000),
            AppRow("b", "Beta", system = false, cacheBytes = 2_000_000),
        )
    private val opened = mutableListOf<String>()

    private fun route(access: AccessState) =
        StateRestorationTester(compose).also {
            it.setContent {
                CacheHelperRoute(
                    access = Access(access),
                    load = { _, sizes -> if (sizes) apps else apps.map { app -> app.copy(cacheBytes = null) } },
                    open = { _, packageName -> opened.add(packageName) },
                )
            }
        }

    private fun text(text: String) = compose.onNodeWithText(text, substring = true)

    @Test
    fun withoutUsageAccessThereAreNoSizesAndNoSizeSort() {
        route(AccessState.Needed)
        text("Sizes need usage access").assertExists()
        text("(reported)").assertDoesNotExist()
        compose.onNodeWithText("Size").assertDoesNotExist()
        compose.onNodeWithText("Allow").performClick()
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
