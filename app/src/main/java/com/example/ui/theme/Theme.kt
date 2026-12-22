package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SeafoamBright,
    onPrimary = AbyssalBackground,
    primaryContainer = OceanTeal,
    onPrimaryContainer = SeafoamSoft,
    secondary = AmberBright,
    onSecondary = AbyssalBackground,
    secondaryContainer = Color(0xFF4F3010),
    onSecondaryContainer = AmberSoft,
    background = AbyssalBackground,
    onBackground = FoamWhite,
    surface = AbyssalSurface,
    onSurface = FoamWhite,
    surfaceVariant = AbyssalCard,
    onSurfaceVariant = FoamMuted
)

private val LightColorScheme = lightColorScheme(
    primary = OceanTeal,
    onPrimary = Color.White,
    primaryContainer = SeafoamSoft,
    onPrimaryContainer = OceanTeal,
    secondary = AmberHook,
    onSecondary = Color.White,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = Color(0xFF4B2804),
    background = Color.White,
    onBackground = OnSurfaceDark,
    surface = SurfaceCardLight,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceContainerLight,
    onSurfaceVariant = OnSurfaceMuted
)

@Composable
fun RastgeleFishingTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
