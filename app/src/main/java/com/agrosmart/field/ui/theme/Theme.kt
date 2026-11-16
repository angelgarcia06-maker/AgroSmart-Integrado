package com.agrosmart.field.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = CardWhite,
    primaryContainer = ForestGreen.copy(alpha = 0.12f),
    onPrimaryContainer = ForestGreen,
    secondary = LeafGreen,
    onSecondary = CardWhite,
    secondaryContainer = LeafGreen.copy(alpha = 0.15f),
    onSecondaryContainer = ForestGreen,
    tertiary = OliveGreen,
    onTertiary = CardWhite,
    background = CreamBackground,
    onBackground = DarkText,
    surface = CardWhite,
    onSurface = DarkText,
    surfaceVariant = CreamBackground,
    onSurfaceVariant = MutedText,
    outline = BorderSubtle,
    error = CriticalRed,
    onError = CardWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = LeafGreen,
    onPrimary = CardWhite,
    secondary = OliveGreen,
    onSecondary = CardWhite,
    background = DarkText,
    onBackground = CreamBackground,
    surface = Color(0xFF293D32),
    onSurface = CreamBackground,
    outline = Color(0xFF3E5448),
    error = CriticalRed,
    onError = CardWhite
)

@Composable
fun AgroSmartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
