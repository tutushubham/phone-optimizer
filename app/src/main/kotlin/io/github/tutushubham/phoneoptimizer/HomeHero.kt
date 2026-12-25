package io.github.tutushubham.phoneoptimizer

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.GaugeRing
import io.github.tutushubham.designsystem.RingGauge
import io.github.tutushubham.device.BatteryReader
import io.github.tutushubham.device.MemoryReader
import io.github.tutushubham.device.StorageReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat

private const val REFRESH_MILLIS = 10_000L

/** The space of one store: a total above zero and an available amount within it. */
internal data class Space(
    val totalBytes: Long,
    val availableBytes: Long,
) {
    val usedFraction: Float get() = (totalBytes - availableBytes).toFloat() / totalBytes
}

internal fun space(
    total: Long?,
    available: Long?,
): Space? = if (total != null && total > 0 && available != null && available in 0..total) Space(total, available) else null

/** What Home's rings draw. A null is not reported by this phone. */
internal data class HeroFigures(
    val storage: Space?,
    val memory: Space?,
    val batteryPercent: Int?,
)

/** Storage and memory on start and every 10 s while visible, the battery on each change; nothing in background. */
@Composable
internal fun rememberHeroFigures(): HeroFigures {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    val storageReader = remember(context) { StorageReader(context) }
    val memoryReader = remember(context) { MemoryReader(context) }

    fun storage() = storageReader.read().let { space(it.totalBytes?.value, it.availableBytes?.value) }

    fun memory() = memoryReader.read().let { space(it.totalBytes.value, it.availableBytes.value) }

    // Read once at once, so the first frame has values; both calls are instant.
    var stores by remember(context) { mutableStateOf(storage() to memory()) }
    var battery by remember(context) { mutableStateOf(stickyBattery(context)) }
    LaunchedEffect(context, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch { BatteryReader(context).battery().collect { battery = it.levelPercent?.value } }
            while (true) {
                stores = withContext(Dispatchers.Default) { storage() to memory() }
                delay(REFRESH_MILLIS)
            }
        }
    }
    return HeroFigures(stores.first, stores.second, battery)
}

// The battery broadcast is sticky, so the first frame already has the level.
private fun stickyBattery(context: Context): Int? {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    return if (level >= 0 && scale > 0) level * 100 / scale else null
}

/** The hero of Home (docs/screens/home.md): storage, memory and battery rings around the free storage. */
@Composable
internal fun HomeHero(
    figures: HeroFigures,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val percent = remember(locale) { NumberFormat.getPercentInstance(locale) }
    val missing = stringResource(R.string.home_not_reported)

    @Composable
    fun used(space: Space?) = space?.let { stringResource(R.string.home_used, percent.format(it.usedFraction.toDouble())) } ?: missing

    val colors = MaterialTheme.colorScheme
    val rings =
        listOf(
            GaugeRing(stringResource(R.string.home_storage), figures.storage?.usedFraction, used(figures.storage), colors.primary),
            GaugeRing(stringResource(R.string.home_memory), figures.memory?.usedFraction, used(figures.memory), colors.secondary),
            GaugeRing(
                stringResource(R.string.home_battery),
                figures.batteryPercent?.let { it / 100f },
                figures.batteryPercent?.let { percent.format(it / 100.0) } ?: missing,
                colors.tertiary,
            ),
        )
    RingGauge(rings, modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val free = figures.storage?.let { Formatter.formatShortFileSize(context, it.availableBytes) }
            Text(
                free ?: missing,
                // The direction comes from the words, so "23 GB" is not turned round in a mirrored layout.
                style =
                    (if (free == null) MaterialTheme.typography.titleMedium else DsTokens.numbers.large)
                        .copy(textDirection = TextDirection.Content),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.home_storage_free),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
