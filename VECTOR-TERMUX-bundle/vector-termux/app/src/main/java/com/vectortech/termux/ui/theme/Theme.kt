package com.vectortech.termux.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Material 3 dark color scheme tuned to the VECTOR palette. */
private val VectorColorScheme = darkColorScheme(
    primary = VectorColors.NeonCyan,
    onPrimary = VectorColors.BgVoid,
    primaryContainer = VectorColors.BgPanelAlt,
    onPrimaryContainer = VectorColors.NeonCyan,
    secondary = VectorColors.NeonViolet,
    onSecondary = VectorColors.BgVoid,
    tertiary = VectorColors.NeonMagenta,
    onTertiary = VectorColors.BgVoid,
    background = VectorColors.BgVoid,
    onBackground = VectorColors.TextPrimary,
    surface = VectorColors.BgPanel,
    onSurface = VectorColors.TextPrimary,
    surfaceVariant = VectorColors.BgPanelAlt,
    onSurfaceVariant = VectorColors.TextSecondary,
    outline = VectorColors.StrokeSubtle,
    error = VectorColors.StatusErr,
    onError = VectorColors.BgVoid,
)

/**
 * The one and only app theme. VECTOR TERMUX is always dark — there is no light scheme,
 * so we ignore [isSystemInDarkTheme] on purpose.
 */
@Composable
fun VectorTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = VectorColors.BgVoid.toArgb()
            window.navigationBarColor = VectorColors.BgVoid.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }
    MaterialTheme(
        colorScheme = VectorColorScheme,
        typography = VectorTypography,
        content = content
    )
}
