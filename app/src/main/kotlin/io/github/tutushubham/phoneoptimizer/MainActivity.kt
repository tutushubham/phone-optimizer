package io.github.tutushubham.phoneoptimizer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dagger.hilt.android.AndroidEntryPoint
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.feature.FeatureRegistry
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var registry: FeatureRegistry

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { PhoneOptimizerApp(registry) }
    }
}

// Fallback when dynamic colour is off; replaced by the generated scheme from the seeds (design-system.md 3).
private val SeedPrimary = Color(0xFF2F6F73)

@Composable
fun PhoneOptimizerApp(registry: FeatureRegistry) {
    val dark = isSystemInDarkTheme()
    DsTheme(
        colorScheme = if (dark) darkColorScheme(primary = SeedPrimary) else lightColorScheme(primary = SeedPrimary),
        darkTheme = dark,
        dynamicColor = true,
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AppShell(registry)
        }
    }
}
