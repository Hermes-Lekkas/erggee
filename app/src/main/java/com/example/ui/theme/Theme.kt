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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFE2D3FF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0x33FFFFFF),
    onPrimaryContainer = Color(0xFFE6E1E5),
    secondary = Color(0xFFA5C4FF),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000), // Pure AMOLED Black
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0x11FFFFFF), // Translucent Glass Surface
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0x22FFFFFF), // Translucent Highlight Option
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0x33FFFFFF) // Micro-borders for glass panels
)

private val LightColorScheme = DarkColorScheme // Enforce dark theme for sleek design

@Composable
fun Theme(
    darkTheme: Boolean = true,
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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
