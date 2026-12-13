package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheQueueTest {
    private val queue = GuidedQueue(listOf("c", "a", "b"))

    @Test
    fun queueFollowsTheOrderOfTicking() {
        val state =
            CacheHelperState()
                .toggle("c")
                .toggle("z")
                .toggle("a")
                .toggle("z")
        assertEquals(listOf("c", "a"), state.selected)
    }

    @Test
    fun forwardAndBackStayInRange() {
        assertEquals("c", queue.back().current)
        assertEquals("a", queue.forward().current)
        val end =
            queue
                .forward()
                .forward()
                .forward()
                .forward()
        assertTrue(end.done)
        assertNull(end.current)
        assertEquals("b", end.back().current)
    }

    @Test
    fun uninstalledAppsLeaveTheQueueAndThePositionHolds() {
        val atA = queue.forward()
        assertEquals("a", atA.reconcile(setOf("a", "b")).current)
        assertEquals("b", atA.reconcile(setOf("c", "b")).current)
        assertEquals(1, atA.reconcile(setOf("c", "b")).removed)
        assertEquals(atA, atA.reconcile(setOf("a", "b", "c")))
    }

    @Test
    fun sortPutsSystemAppsLastByNameAndUnknownSizesLastBySize() {
        val apps =
            listOf(
                AppRow("s", "Alpha", system = true, cacheBytes = 5),
                AppRow("b", "beta", system = false),
                AppRow("g", "Gamma", system = false, cacheBytes = 9),
            )
        assertEquals(listOf("b", "g", "s"), visibleApps(apps, "", bySize = false).map { it.packageName })
        assertEquals(listOf("g", "s", "b"), visibleApps(apps, "", bySize = true).map { it.packageName })
        assertEquals(listOf("g"), visibleApps(apps, " gam ", bySize = false).map { it.packageName })
    }
}
