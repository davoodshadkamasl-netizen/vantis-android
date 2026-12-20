package io.nekohasekai.sfa.compose.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme =
    darkColorScheme(
        primary = VantisBlue,
        onPrimary = VantisDeepBackground,
        primaryContainer = VantisBlueSurface,
        onPrimaryContainer = VantisText,
        secondary = VantisSecondaryText,
        onSecondary = VantisDeepBackground,
        secondaryContainer = VantisSurface,
        onSecondaryContainer = VantisText,
        tertiary = VantisGreen,
        onTertiary = VantisDeepBackground,
        tertiaryContainer = VantisPurple,
        onTertiaryContainer = VantisText,
        background = VantisBackground,
        onBackground = VantisText,
        surface = VantisBackground,
        onSurface = VantisText,
        surfaceDim = VantisDeepBackground,
        surfaceBright = VantisSurface,
        surfaceContainerLowest = VantisDeepBackground,
        surfaceContainerLow = VantisBackground,
        surfaceContainer = VantisSurface,
        surfaceContainerHigh = VantisSurface,
        surfaceContainerHighest = VantisBlueSurface,
        surfaceVariant = VantisSurface,
        onSurfaceVariant = VantisSecondaryText,
        error = Color(0xFFFF6B78),
        onError = VantisDeepBackground,
        errorContainer = VantisSurface,
        onErrorContainer = VantisText,
        outline = VantisSecondaryText,
        outlineVariant = VantisSurface,
        inverseSurface = VantisText,
        inverseOnSurface = VantisDeepBackground,
        inversePrimary = VantisBlueSurface,
        surfaceTint = VantisBlue,
        scrim = VantisDeepBackground,
    )

// Retained for a future explicitly approved light-mode release; not selected by the app.
private val LightColorScheme =
    lightColorScheme(
        primary = SingBoxPrimary,
        secondary = SingBoxPrimaryDark,
        tertiary = LogBlue,
    )

@Immutable
data class StatusColors(
    val good: Color,
    val medium: Color,
    val bad: Color,
    val info: Color,
)

private val DarkStatusColors =
    StatusColors(
        good = VantisBrightGreen,
        medium = VantisBlue,
        bad = VantisPurple,
        info = VantisSecondaryText,
    )

private val LightStatusColors =
    StatusColors(
        good = VantisGreen,
        medium = VantisBlue,
        bad = VantisPurple,
        info = VantisSecondaryText,
    )

val LocalStatusColors = staticCompositionLocalOf { DarkStatusColors }

@Composable
fun Theme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(LocalStatusColors provides DarkStatusColors) {
        MaterialTheme(
            colorScheme = DarkColorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}
