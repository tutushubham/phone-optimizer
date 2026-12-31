package io.github.tutushubham.phoneoptimizer

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.tutushubham.designsystem.DsGradient
import io.github.tutushubham.designsystem.DsTheme

// The app palette (docs/design-system.md 3): deep teal, with violet and clay as the second and third accents.
// Home's rings are primary (storage), secondary (memory) and tertiary (battery).
internal val LightPalette: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF00696C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFA6EFF0),
        onPrimaryContainer = Color(0xFF002021),
        secondary = Color(0xFF5E4FA8),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE7DEFF),
        onSecondaryContainer = Color(0xFF1B0261),
        tertiary = Color(0xFF9A4F12),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDCC4),
        onTertiaryContainer = Color(0xFF2F1400),
        background = Color(0xFFF6FAF9),
        onBackground = Color(0xFF171D1D),
        surface = Color(0xFFF6FAF9),
        onSurface = Color(0xFF171D1D),
        surfaceVariant = Color(0xFFDAE4E4),
        onSurfaceVariant = Color(0xFF3F4949),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F5F4),
        surfaceContainer = Color(0xFFEAEFEE),
        surfaceContainerHigh = Color(0xFFE4E9E8),
        surfaceContainerHighest = Color(0xFFDEE4E3),
        outline = Color(0xFF6F7979),
        outlineVariant = Color(0xFFBEC8C8),
    )

internal val DarkPalette: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF7FE0D3),
        onPrimary = Color(0xFF003733),
        primaryContainer = Color(0xFF00504B),
        onPrimaryContainer = Color(0xFF9DF2E6),
        secondary = Color(0xFFB9A7FF),
        onSecondary = Color(0xFF2E1D6B),
        secondaryContainer = Color(0xFF453784),
        onSecondaryContainer = Color(0xFFE7DEFF),
        tertiary = Color(0xFFFFC58B),
        onTertiary = Color(0xFF4A2800),
        tertiaryContainer = Color(0xFF6A3C00),
        onTertiaryContainer = Color(0xFFFFDCC4),
        background = Color(0xFF070D0E),
        onBackground = Color(0xFFDFE9E8),
        surface = Color(0xFF070D0E),
        onSurface = Color(0xFFDFE9E8),
        surfaceVariant = Color(0xFF3F4949),
        onSurfaceVariant = Color(0xFFBCC9C8),
        surfaceContainerLowest = Color(0xFF040809),
        surfaceContainerLow = Color(0xFF111A1B),
        surfaceContainer = Color(0xFF152021),
        surfaceContainerHigh = Color(0xFF1D2829),
        surfaceContainerHighest = Color(0xFF283334),
        outline = Color(0xFF879392),
        outlineVariant = Color(0xFF2F3B3C),
    )

internal val LightGradient = DsGradient(top = Color(0xFFCDEDEA), bottom = Color(0xFFF6FAF9))
internal val DarkGradient = DsGradient(top = Color(0xFF12393A), bottom = Color(0xFF070D0E))

/** The app's theme. With [wallpaperColors] the colours come from the wallpaper in place of the app's own. */
@Composable
internal fun PhoneTheme(
    dark: Boolean,
    wallpaperColors: Boolean = false,
    content: @Composable () -> Unit,
) {
    DsTheme(
        colorScheme = if (dark) DarkPalette else LightPalette,
        darkTheme = dark,
        dynamicColor = wallpaperColors,
        gradient = if (dark) DarkGradient else LightGradient,
        content = content,
    )
}
