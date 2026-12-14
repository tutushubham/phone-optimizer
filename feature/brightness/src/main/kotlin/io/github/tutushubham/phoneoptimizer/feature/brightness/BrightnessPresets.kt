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

/** [previous] is what Restore puts back; [applied] is what the phone reported after our last change. */
internal data class Saved(
    val previous: Brightness,
    val applied: Brightness,
)

/** F5.2: kept on disk, so Restore works after the app is killed. */
internal class SavedBrightness(
    context: Context,
) {
    private val preferences = context.applicationContext.getSharedPreferences("brightness_previous", Context.MODE_PRIVATE)

    fun load(): Saved? {
        if (!preferences.contains(PREVIOUS_LEVEL)) return null
        return Saved(
            Brightness(preferences.getBoolean(PREVIOUS_AUTO, false), preferences.getInt(PREVIOUS_LEVEL, 0)),
            Brightness(preferences.getBoolean(APPLIED_AUTO, false), preferences.getInt(APPLIED_LEVEL, 0)),
        )
    }

    /** On disk when it returns true. */
    fun save(saved: Saved): Boolean =
        preferences
            .edit()
            .putBoolean(PREVIOUS_AUTO, saved.previous.auto)
            .putInt(PREVIOUS_LEVEL, saved.previous.level)
            .putBoolean(APPLIED_AUTO, saved.applied.auto)
            .putInt(APPLIED_LEVEL, saved.applied.level)
            .commit()

    fun clear() {
        preferences.edit().clear().commit()
    }

    private companion object {
        const val PREVIOUS_AUTO = "previous_auto"
        const val PREVIOUS_LEVEL = "previous_level"
        const val APPLIED_AUTO = "applied_auto"
        const val APPLIED_LEVEL = "applied_level"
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

    /** The values from before this change, or null when nothing or not everything was changed. */
    suspend fun apply(preset: Preset): Brightness? =
        mutex.withLock {
            val before = settings.read() ?: return null
            val level = if (preset == Preset.TwentyPercent) settingFor(20) else before.level
            val target = Brightness(auto = false, level = level)
            // Still showing our own last change: keep the older values, or a second tap would lose them.
            val previous = saved.load()?.takeIf { it.applied == before }?.previous ?: before
            val done =
                confirmed {
                    // No change before the previous values are on disk.
                    if (!saved.save(Saved(previous, target))) return@confirmed false
                    val written =
                        settings.writeAuto(false) && (preset != Preset.TwentyPercent || settings.writeLevel(level))
                    // The phone may round the level: remember what it says, also after a half-done change.
                    saved.save(Saved(previous, settings.read() ?: target))
                    written
                }
            before.takeIf { done }
        }

    /** True when both saved values are back; only then are they forgotten. */
    suspend fun restore(): Boolean =
        mutex.withLock {
            val previous = saved.load()?.previous ?: return false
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
