package io.github.tutushubham.phoneoptimizer.feature.brightness

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.roundToInt

private const val MAX_SETTING = 255

/** F5.1: the system setting (1..255) for [percent]. */
internal fun settingFor(percent: Int): Int = (percent * MAX_SETTING / 100f).roundToInt().coerceIn(1, MAX_SETTING)

internal fun percentOf(setting: Int): Int = (setting * 100f / MAX_SETTING).roundToInt().coerceIn(0, 100)

/** The two system settings this feature touches, as the phone reports them. */
internal data class Brightness(
    val auto: Boolean,
    val level: Int,
)

internal enum class Preset { AutoOff, TwentyPercent }

/** The only access to system settings in this feature. */
internal interface BrightnessSettings {
    /** Null when either value cannot be read. */
    fun read(): Brightness?

    fun writeAuto(auto: Boolean): Boolean

    fun writeLevel(level: Int): Boolean
}

internal class SystemBrightnessSettings(
    private val resolver: ContentResolver,
) : BrightnessSettings {
    override fun read(): Brightness? =
        try {
            val mode = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE)
            val level = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS)
            Brightness(mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC, level)
        } catch (_: Settings.SettingNotFoundException) {
            null
        }

    override fun writeAuto(auto: Boolean) =
        write(
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            if (auto) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )

    override fun writeLevel(level: Int) = write(Settings.System.SCREEN_BRIGHTNESS, level)

    // The grant can be taken away at any moment.
    private fun write(
        name: String,
        value: Int,
    ): Boolean =
        try {
            Settings.System.putInt(resolver, name, value)
        } catch (_: SecurityException) {
            false
        }
}

/** F5.2: what Restore puts back, kept on disk so it works after the app is killed. */
internal class SavedBrightness(
    context: Context,
) {
    private val preferences = context.applicationContext.getSharedPreferences("brightness_previous", Context.MODE_PRIVATE)

    fun load(): Brightness? {
        if (!preferences.contains(PREVIOUS_LEVEL)) return null
        return Brightness(preferences.getBoolean(PREVIOUS_AUTO, false), preferences.getInt(PREVIOUS_LEVEL, 0))
    }

    /** On disk when it returns true. */
    fun save(previous: Brightness): Boolean =
        preferences
            .edit()
            .putBoolean(PREVIOUS_AUTO, previous.auto)
            .putInt(PREVIOUS_LEVEL, previous.level)
            .commit()

    fun clear() {
        preferences.edit().clear().commit()
    }

    private companion object {
        const val PREVIOUS_AUTO = "previous_auto"
        const val PREVIOUS_LEVEL = "previous_level"
    }
}

internal val BRIGHTNESS_FEATURE = FeatureId("brightness")

/** The keys the safety pipeline lets through; anything else counts as protected. */
internal val BRIGHTNESS_KEYS = listOf(Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS)

/**
 * Applies a preset or restores, through [safety] so each change is in the local history. The tap that calls
 * [apply] or [restore] is the confirmation: the screen shows the current values beside the buttons.
 */
internal class BrightnessPresets(
    private val settings: BrightnessSettings,
    private val saved: SavedBrightness,
    private val safety: Safety,
) {
    private val mutex = Mutex()

    fun current(): Brightness? = settings.read()

    fun canRestore(): Boolean = saved.load() != null

    /** The values Restore will put back, or null when nothing or not everything was changed. */
    suspend fun apply(preset: Preset): Brightness? =
        mutex.withLock {
            val before = settings.read() ?: return null
            // Only Restore forgets the saved values: a later preset must not replace the original.
            val previous = saved.load() ?: before
            val done =
                confirmed {
                    // No change before the previous values are on disk.
                    saved.save(previous) &&
                        settings.writeAuto(false) &&
                        (preset != Preset.TwentyPercent || settings.writeLevel(settingFor(20)))
                }
            previous.takeIf { done }
        }

    /** True when both saved values are back; only then are they forgotten. */
    suspend fun restore(): Boolean =
        mutex.withLock {
            val previous = saved.load() ?: return false
            confirmed {
                val done = settings.writeLevel(previous.level) && settings.writeAuto(previous.auto)
                if (done) saved.clear()
                done
            }
        }

    // Fails closed: without a confirmation from the pipeline nothing is written.
    private suspend fun confirmed(change: () -> Boolean): Boolean {
        val confirmation = safety.preview(BRIGHTNESS_FEATURE, BRIGHTNESS_KEYS).confirm() ?: return false
        var done = false
        safety.execute(confirmation) { keys ->
            done = change()
            ActionResult(if (done) ActionStatus.Done else ActionStatus.Interrupted, if (done) keys.size else 0)
        }
        return done
    }
}
