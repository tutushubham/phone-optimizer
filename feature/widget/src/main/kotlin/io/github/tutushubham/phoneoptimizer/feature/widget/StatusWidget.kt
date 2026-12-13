package io.github.tutushubham.phoneoptimizer.feature.widget

import android.content.Context
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import io.github.tutushubham.device.BatteryReader
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.widgetkit.DsWidgetTheme
import io.github.tutushubham.widgetkit.RefreshingWidgetReceiver
import io.github.tutushubham.widgetkit.StatusWidgetContent
import io.github.tutushubham.widgetkit.WidgetAction
import io.github.tutushubham.widgetkit.deepLinkAction
import io.github.tutushubham.widgetkit.widgetActions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Date

/** The widget's buttons. Each opens the app with `phoneoptimizer://widget/<id>`; `screen` is opened from there. */
enum class WidgetButton(
    override val id: String,
    override val label: Int,
    override val spokenLabel: Int,
    override val icon: Int,
    internal val screen: SystemScreen?,
) : WidgetAction {
    BatterySaver(
        "battery-saver",
        R.string.widget_saver,
        R.string.widget_saver_spoken,
        R.drawable.ic_widget_saver,
        SystemScreen.BatterySaver,
    ),
    Display(
        "display",
        R.string.widget_display,
        R.string.widget_display_spoken,
        R.drawable.ic_widget_display,
        SystemScreen.Display,
    ),
    Open("open", R.string.widget_open, R.string.widget_open_spoken, R.drawable.ic_widget_open, null),
    ;

    override val order: Int get() = ordinal

    val uri: Uri get() = Uri.parse("phoneoptimizer://widget/$id")

    override fun onClick(context: Context): Action = deepLinkAction(context, uri)
}

/** Opens the system screen a widget link asks for. False only when the phone has no such screen. */
fun openWidgetLink(
    uri: Uri?,
    open: (SystemScreen) -> Boolean,
): Boolean {
    val screen = WidgetButton.entries.firstOrNull { it.uri == uri }?.screen ?: return true
    return open(screen)
}

/** What the widget shows for [status]. A value the phone does not report is left out, never guessed. */
@Composable
internal fun StatusWidgetBody(status: BatteryStatus?) {
    val context = LocalContext.current
    val level = status?.levelPercent
    val state =
        listOfNotNull(
            status?.charging?.let {
                context.getString(
                    when (it) {
                        ChargingState.Charging -> R.string.widget_charging
                        ChargingState.Discharging -> R.string.widget_discharging
                        ChargingState.Full -> R.string.widget_full
                        ChargingState.NotCharging -> R.string.widget_not_charging
                    },
                )
            },
            status?.temperatureCelsius?.let { context.getString(R.string.widget_temperature, it.value) },
        ).joinToString(" · ")
    StatusWidgetContent(
        title =
            level?.let { context.getString(R.string.widget_level, it.value) }
                ?: context.getString(R.string.widget_level_unknown),
        lines =
            if (level == null) {
                listOf(context.getString(R.string.widget_unavailable))
            } else {
                val time = DateFormat.getTimeFormat(context).format(Date.from(level.timestamp))
                listOf(state, context.getString(R.string.widget_updated, time)).filter { it.isNotEmpty() }
            },
        actions = widgetActions(context, WidgetButton.entries),
        compactAction = WidgetButton.Open,
    )
}

/** F3: battery at a glance and three shortcuts, identical in both flavors. No ad, no permission of its own. */
class StatusWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val reader = BatteryReader(context)
        // The battery broadcast is sticky, so this answers at once; the limit keeps a silent phone from hanging.
        val first = withTimeoutOrNull(READ_LIMIT_MILLIS) { reader.battery().first() }
        provideContent {
            // Collected here: a live Glance session is recomposed, not started again.
            val status by remember { reader.battery() }.collectAsState(initial = first)
            // Dynamic colour exists on every supported version, so these fallbacks are not used.
            DsWidgetTheme(light = lightColorScheme(), dark = darkColorScheme()) {
                StatusWidgetBody(status)
            }
        }
    }

    private companion object {
        const val READ_LIMIT_MILLIS = 2_000L
    }
}

class StatusWidgetReceiver : RefreshingWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StatusWidget()
}
