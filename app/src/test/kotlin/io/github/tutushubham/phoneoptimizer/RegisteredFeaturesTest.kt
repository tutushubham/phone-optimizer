package io.github.tutushubham.phoneoptimizer

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.phoneoptimizer.di.DistributionGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** D5 registry test on the real Hilt graph, once per flavor: a PP or unpromoted PC feature in play fails CI, not launch. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class RegisteredFeaturesTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var entries: Set<@JvmSuppressWildcards FeatureEntry>

    @Test
    fun registeredFeaturesHaveAClassThisFlavorAllows() {
        hilt.inject()
        // Carried from #13: a registry with nothing in it would pass the class check on nothing.
        assertTrue("no feature registered", entries.isNotEmpty())
        val shared = setOf("battery", "brightness", "cache-helper", "memory", "shortcuts")
        assertEquals(shared + flavorFeatures, entries.map { it.id.value }.toSet())
        assertEquals(emptyList<String>(), DistributionGate.violations(entries, DistributionGate.allowed))
    }
}
