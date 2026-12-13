package io.github.tutushubham.phoneoptimizer.feature.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.tutushubham.device.BatteryReader
import io.github.tutushubham.device.BatteryStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal enum class Plug { Ac, Usb, Wireless, Dock }

internal data class BatteryReading(
    val status: BatteryStatus,
    val plug: Plug?,
)

internal fun plugOf(extra: Int): Plug? =
    when (extra) {
        BatteryManager.BATTERY_PLUGGED_AC -> Plug.Ac
        BatteryManager.BATTERY_PLUGGED_USB -> Plug.Usb
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> Plug.Wireless
        BatteryManager.BATTERY_PLUGGED_DOCK -> Plug.Dock
        else -> null
    }

// `device` does not report the plug type yet, so it is read from the same sticky broadcast here.
private fun readPlug(context: Context): Plug? {
    val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    return plugOf(sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0)
}

internal fun readings(
    reader: BatteryReader,
    plug: () -> Plug?,
): Flow<BatteryReading> = reader.battery().map { BatteryReading(it, plug()) }

/** Listens only while the screen collects, so nothing runs in the background (F1.4). */
internal class BatteryViewModel(
    reader: BatteryReader,
    plug: () -> Plug?,
) : ViewModel() {
    val reading: StateFlow<BatteryReading?> =
        readings(reader, plug).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    constructor(context: Context) : this(BatteryReader(context), { readPlug(context.applicationContext) })
}

@Composable
internal fun rememberBatteryReading(): BatteryReading? {
    val context = LocalContext.current.applicationContext
    val flow = remember(context) { readings(BatteryReader(context)) { readPlug(context) } }
    val reading by flow.collectAsStateWithLifecycle(initialValue = null)
    return reading
}
