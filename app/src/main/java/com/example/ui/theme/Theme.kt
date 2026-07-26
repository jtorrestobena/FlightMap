package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = FlightPrimaryLight,
    onPrimary = FlightOnPrimaryLight,
    primaryContainer = FlightPrimaryContainerLight,
    onPrimaryContainer = FlightOnPrimaryContainerLight,
    secondary = FlightSecondaryLight,
    onSecondary = FlightOnSecondaryLight,
    secondaryContainer = FlightSecondaryContainerLight,
    onSecondaryContainer = FlightOnSecondaryContainerLight,
    tertiary = FlightTertiaryLight,
    onTertiary = FlightOnTertiaryLight,
    tertiaryContainer = FlightTertiaryContainerLight,
    onTertiaryContainer = FlightOnTertiaryContainerLight,
    background = FlightBackgroundLight,
    onBackground = FlightOnBackgroundLight,
    surface = FlightSurfaceLight,
    onSurface = FlightOnSurfaceLight,
    surfaceVariant = FlightSurfaceVariantLight,
    onSurfaceVariant = FlightOnSurfaceVariantLight,
    outlineVariant = FlightOutlineVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = FlightPrimaryDark,
    onPrimary = FlightOnPrimaryDark,
    primaryContainer = FlightPrimaryContainerDark,
    onPrimaryContainer = FlightOnPrimaryContainerDark,
    secondary = FlightSecondaryDark,
    onSecondary = FlightOnSecondaryDark,
    secondaryContainer = FlightSecondaryContainerDark,
    onSecondaryContainer = FlightOnSecondaryContainerDark,
    tertiary = FlightTertiaryDark,
    onTertiary = FlightOnTertiaryDark,
    tertiaryContainer = FlightTertiaryContainerDark,
    onTertiaryContainer = FlightOnTertiaryContainerDark,
    background = FlightBackgroundDark,
    onBackground = FlightOnBackgroundDark,
    surface = FlightSurfaceDark,
    onSurface = FlightOnSurfaceDark,
    surfaceVariant = FlightSurfaceVariantDark,
    onSurfaceVariant = FlightOnSurfaceVariantDark,
    outlineVariant = FlightOutlineVariantDark
)

@Composable
fun FlightTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep false to enforce High Density theme design
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
