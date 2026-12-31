package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private const val MOST_SAMPLES = 60

/**
 * The readings [value] gave since the screen was opened, oldest first; a reading without a number is a gap. Kept
 * while the screen is on the back stack, and only what was seen: nothing is read in the background.
 */
@Composable
internal fun <T : Any> rememberSinceOpened(
    reading: T?,
    value: (T) -> Float?,
): List<Float?> {
    var seen by rememberSaveable { mutableStateOf(floatArrayOf()) }
    LaunchedEffect(reading) {
        if (reading != null) seen = (seen + (value(reading) ?: Float.NaN)).let { it.copyOfRange(maxOf(0, it.size - MOST_SAMPLES), it.size) }
    }
    return seen.map { it.takeUnless(Float::isNaN) }
}
