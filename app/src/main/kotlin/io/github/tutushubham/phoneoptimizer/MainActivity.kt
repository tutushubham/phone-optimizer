package io.github.tutushubham.phoneoptimizer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dagger.hilt.android.AndroidEntryPoint
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.phoneoptimizer.feature.widget.openWidgetLink
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.settings.isDark
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var registry: FeatureRegistry

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var access: AccessManager

    // Counts the widget links this phone has no screen for, so a second one shows the message again.
    private var missingScreens by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A widget button is acted on once: not again after rotation, process restore or a launch from Recents.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) openLink(intent)
        // The stored theme is read before the first frame, so a user who chose Dark never sees a light flash.
        val stored = runBlocking { settings.settings.first() }
        setContent { PhoneOptimizerApp(registry, settings, access, stored, missingScreens) }
    }

    /** A widget button while the activity is on top: the user's place in the app is kept. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        if (!openWidgetLink(intent.data, SystemScreens(this)::open)) missingScreens++
    }
}

// Fallback when dynamic colour is off; replaced by the generated scheme from the seeds (design-system.md 3).
private val SeedPrimary = Color(0xFF2F6F73)

@Composable
fun PhoneOptimizerApp(
    registry: FeatureRegistry,
    settings: SettingsRepository,
    access: AccessManager,
    stored: Settings,
    missingScreens: Int = 0,
    history: HistoryStore = HistoryStore(LocalContext.current),
) {
    val current by remember(settings) { settings.settings }.collectAsState(initial = stored)
    val about = aboutFacts(LocalContext.current)
    var showMissing by rememberSaveable(missingScreens) { mutableStateOf(missingScreens > 0) }
    val dark = current.themeMode.isDark()
    SystemBarsFor(dark)
    DsTheme(
        colorScheme = if (dark) darkColorScheme(primary = SeedPrimary) else lightColorScheme(primary = SeedPrimary),
        darkTheme = dark,
        dynamicColor = true,
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AppShell(registry, settings, access, about, history)
        }
        if (showMissing) {
            AlertDialog(
                onDismissRequest = { showMissing = false },
                confirmButton = {
                    TextButton(onClick = { showMissing = false }) { Text(stringResource(android.R.string.ok)) }
                },
                text = { Text(stringResource(R.string.widget_missing_screen)) },
            )
        }
    }
}

// The scrims enableEdgeToEdge() uses by default for a three-button navigation bar.
private val LightScrim = Color(0xE6FFFFFF).toArgb()
private val DarkScrim = Color(0x801B1B1B).toArgb()

/** The system bar icons follow the app's theme, which may differ from the system's. */
@Composable
private fun SystemBarsFor(dark: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, dark) {
        val transparent = android.graphics.Color.TRANSPARENT
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(transparent, transparent) { dark },
            navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { dark },
        )
        onDispose {}
    }
}
