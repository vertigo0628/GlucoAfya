package com.glucoafya.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Teal500,
    onPrimary = Color(0xFF002018),
    primaryContainer = Teal700,
    onPrimaryContainer = Teal100,
    secondary = SlateGray,
    onSecondary = Color(0xFFFFFFFF),
    background = DarkBackground,
    onBackground = OnSurface,
    surface = SurfaceDark,
    onSurface = OnSurface,
    surfaceVariant = CardDark,
    onSurfaceVariant = OnCard,
    error = GlucoseVeryHigh,
)

private val LightColorScheme = lightColorScheme(
    primary = Teal700,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Teal100,
    onPrimaryContainer = Color(0xFF002018),
    secondary = SlateGray,
    onSecondary = Color(0xFFFFFFFF),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = SlateGray100,
    onSurfaceVariant = LightMuted,
    error = GlucoseVeryHigh,
)

@Composable
fun GlucoAfyaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
