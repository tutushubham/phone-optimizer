package io.github.tutushubham.phoneoptimizer

import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.settings.helpTopics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/**
 * X4 on the real Hilt graph, once per flavor: every feature in this build has a Help topic with text that resolves,
 * and Help names no feature that is not in the build (the topics are built from the registry, so a removed one has none).
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class HelpCoverageTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var entries: Set<@JvmSuppressWildcards FeatureEntry>

    @Test
    fun everyPresentFeatureHasHelpTextAndHelpHasNothingElse() {
        hilt.inject()
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val topics = helpTopics(FeatureRegistry(entries))

        assertTrue("no feature registered", entries.isNotEmpty())
        assertEquals(entries.map { it.id.value }.toSet(), topics.map { it.id }.toSet())
        entries.forEach { feature ->
            assertTrue("${feature.id} has no help text", feature.help.isNotEmpty())
            feature.help.forEach {
                assertTrue(context.getString(it.question).isNotBlank())
                assertTrue(context.getString(it.answer).isNotBlank())
            }
        }
    }
}
