package io.github.tutushubham.phoneoptimizer

import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.phoneoptimizer.di.DistributionGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** D5 registry test; runs once per flavor. */
class DistributionGateTest {
    @Test
    fun policyGivesThisFlavorItsClasses() {
        assertTrue(DistributionClass.PS in DistributionGate.allowed)
        if (BuildConfig.FLAVOR == "play") {
            assertFalse(DistributionClass.PP in DistributionGate.allowed)
            assertFalse(DistributionClass.PC in DistributionGate.allowed)
        } else {
            assertEquals(DistributionClass.entries.toSet(), DistributionGate.allowed)
        }
    }

    @Test
    fun playSafeFeaturePasses() {
        assertEquals(emptyList<String>(), DistributionGate.violations(listOf(FakeFeature("ok")), setOf(DistributionClass.PS)))
    }

    @Test
    fun problematicFeatureFailsInPlay() {
        val entries = listOf(FakeFeature("ok"), FakeFeature("stop-apps", distributionClass = DistributionClass.PP))
        assertEquals(1, DistributionGate.violations(entries, DistributionGate.parse("PS")).size)
    }

    @Test
    fun conditionalFeatureFailsUntilPromoted() {
        val entries = listOf(FakeFeature("media", distributionClass = DistributionClass.PC))
        assertEquals(1, DistributionGate.violations(entries, DistributionGate.parse("PS")).size)
        assertEquals(0, DistributionGate.violations(entries, DistributionGate.parse("PS, PC")).size)
    }
}
