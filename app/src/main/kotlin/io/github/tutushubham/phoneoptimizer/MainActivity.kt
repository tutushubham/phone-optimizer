package io.github.tutushubham.phoneoptimizer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import dagger.hilt.android.AndroidEntryPoint
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.phoneoptimizer.feature.widget.openWidgetLink
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var registry: FeatureRegistry

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A widget button is acted on once: not again after rotation, process restore or a launch from Recents.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        val missing =
            savedInstanceState == null && !fromHistory && !openWidgetLink(intent.data, SystemScreens(this)::open)
        setContent { PhoneOptimizerApp(registry, missingScreen = missing) }
    }
}

// Fallback when dynamic colour is off; replaced by the generated scheme from the seeds (design-system.md 3).
private val SeedPrimary = Color(0xFF2F6F73)

@Composable
fun PhoneOptimizerApp(
    registry: FeatureRegistry,
    missingScreen: Boolean = false,
) {
    var showMissing by rememberSaveable { mutableStateOf(missingScreen) }
    val dark = isSystemInDarkTheme()
    DsTheme(
        colorScheme = if (dark) darkColorScheme(primary = SeedPrimary) else lightColorScheme(primary = SeedPrimary),
        darkTheme = dark,
        dynamicColor = true,
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AppShell(registry)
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
