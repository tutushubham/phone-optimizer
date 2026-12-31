package io.github.tutushubham.phoneoptimizer.feature.brightness

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

internal class FakeSettings(
    var now: Brightness? = Brightness(auto = true, level = 163),
) : BrightnessSettings {
    val writes = mutableListOf<String>()
    var refuseLevel = false
    var refuseAuto = false
    var onWrite: () -> Unit = {}

    override fun read() = now

    override fun writeAuto(auto: Boolean): Boolean {
        onWrite()
        if (refuseAuto) return false
        writes += "auto=$auto"
        now = now?.copy(auto = auto)
        return true
    }

    override fun writeLevel(level: Int): Boolean {
        onWrite()
        if (refuseLevel) return false
        writes += "level=$level"
        now = now?.copy(level = level)
        return true
    }
}

internal class FakeHistory : HistoryStore {
    val list = mutableListOf<HistoryEntry>()
    override val entries = MutableStateFlow(emptyList<HistoryEntry>())

    override suspend fun add(entry: HistoryEntry) {
        list += entry
    }

    override suspend fun clear() {
        list.clear()
    }
}

@RunWith(RobolectricTestRunner::class)
class BrightnessPresetsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val phone = FakeSettings()
    private val history = FakeHistory()

    // A new instance each time reads the file again, as after the app was killed.
    private fun presets() = BrightnessPresets(phone, SavedBrightness(context), Safety({ it !in BRIGHTNESS_KEYS }, history))

    @Test
    fun twentyPercentMapsIntoTheSettingRange() {
        assertEquals(51, settingFor(20))
        assertEquals(1, settingFor(0))
        assertEquals(255, settingFor(100))
        assertEquals(20, percentOf(51))
        assertEquals(64, percentOf(163))
    }

    @Test
    fun previousValuesAreOnDiskBeforeTheFirstWrite() =
        runBlocking {
            val seen = mutableListOf<Brightness?>()
            phone.onWrite = { seen += SavedBrightness(context).load() }

            assertEquals(Brightness(true, 163), presets().apply(Preset.TwentyPercent))

            assertEquals(Brightness(true, 163), seen.first())
            assertEquals(listOf("auto=false", "level=51"), phone.writes)
        }

    @Test
    fun autoOffLeavesTheLevelAlone() =
        runBlocking {
            presets().apply(Preset.AutoOff)

            assertEquals(listOf("auto=false"), phone.writes)
        }

    @Test
    fun restoreAfterSeveralTapsAndARestartReturnsTheOriginal() =
        runBlocking {
            val original = Brightness(true, 163)
            assertEquals(original, presets().apply(Preset.AutoOff))
            assertEquals(original, presets().apply(Preset.TwentyPercent))
            assertEquals(original, presets().apply(Preset.TwentyPercent))

            assertTrue(presets().restore())

            assertEquals(original, phone.now)
            assertFalse(presets().canRestore())
            assertFalse(presets().restore())
        }

    @Test
    fun movingTheSystemSliderBetweenPresetsKeepsTheOriginal() =
        runBlocking {
            presets().apply(Preset.TwentyPercent)
            phone.now = Brightness(auto = false, level = 200)

            assertEquals(Brightness(true, 163), presets().apply(Preset.TwentyPercent))
            presets().restore()

            assertEquals(Brightness(true, 163), phone.now)
        }

    @Test
    fun aHalfDoneRestoreThenAPresetKeepsTheOriginal() =
        runBlocking {
            presets().apply(Preset.TwentyPercent)
            phone.refuseAuto = true
            assertFalse(presets().restore())
            assertEquals(Brightness(false, 163), phone.now)

            phone.refuseAuto = false
            assertEquals(Brightness(true, 163), presets().apply(Preset.TwentyPercent))
            presets().restore()

            assertEquals(Brightness(true, 163), phone.now)
        }

    @Test
    fun aRefusedWriteKeepsTheOriginalAndIsRecordedAsInterrupted() =
        runBlocking {
            phone.refuseLevel = true
            assertNull(presets().apply(Preset.TwentyPercent))
            assertNull(presets().apply(Preset.TwentyPercent))
            assertFalse(presets().restore())
            assertTrue(presets().canRestore())
            assertEquals(List(3) { ActionStatus.Interrupted }, history.list.map { it.result.status })

            phone.refuseLevel = false
            assertTrue(presets().restore())
            assertEquals(Brightness(true, 163), phone.now)
            assertEquals(
                ActionStatus.Done,
                history.list
                    .last()
                    .result.status,
            )
        }

    @Test
    fun unreadableSettingsAreNotChanged() =
        runBlocking {
            phone.now = null

            assertNull(presets().apply(Preset.TwentyPercent))

            assertEquals(emptyList<String>(), phone.writes)
            assertFalse(presets().canRestore())
        }
}
