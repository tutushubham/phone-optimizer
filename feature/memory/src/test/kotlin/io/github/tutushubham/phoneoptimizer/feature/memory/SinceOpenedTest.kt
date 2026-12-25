package io.github.tutushubham.phoneoptimizer.feature.memory

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SinceOpenedTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun keepsTheLastSixtyReadingsAndTheGapsAcrossRecreation() {
        var reading by mutableStateOf<Int?>(null)
        var seen = emptyList<Float?>()
        val restoration = StateRestorationTester(compose)
        restoration.setContent { seen = rememberSinceOpened(reading) { if (it == 2) null else it.toFloat() } }
        compose.waitForIdle()
        assertEquals(emptyList<Float?>(), seen)
        for (next in 1..70) {
            reading = next
            compose.waitForIdle()
        }
        assertEquals(60, seen.size)
        assertEquals(11f, seen.first())
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(70f, seen.last())
        assertEquals(12f, seen.first { it != 11f })
    }

    @Test
    fun aMissingNumberIsAGap() {
        var reading by mutableStateOf<Int?>(1)
        var seen = emptyList<Float?>()
        compose.setContent { seen = rememberSinceOpened(reading) { if (it == 2) null else it.toFloat() } }
        compose.waitForIdle()
        reading = 2
        compose.waitForIdle()
        assertEquals(listOf(1f, null), seen)
    }
}
