package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SleekPurple,
    onPrimary = SleekSurface,
    secondary = SleekPurpleLight,
    onSecondary = SleekPurpleDark,
    secondaryContainer = SleekSecondaryContainer,
    onSecondaryContainer = SleekPurpleDark,
    tertiary = GoldStar,
    background = SleekCharcoal, // Dark background matching primary text color in dark mode
    onBackground = SleekBackground,
    surface = SleekDarkSurface, // Dark purple/charcoal surface for dark mode
    onSurface = SleekBackground,
    surfaceVariant = SleekGrayDark,
    onSurfaceVariant = SleekBackground,
    outline = SleekOutline,
    error = SleekError,
    onError = SleekSurface
)

private val LightColorScheme = lightColorScheme(
    primary = SleekPurple,
    onPrimary = SleekSurface,
    secondary = SleekPurpleLight,
    onSecondary = SleekPurpleDark,
    secondaryContainer = SleekSecondaryContainer,
    onSecondaryContainer = SleekPurpleDark,
    tertiary = GoldStar,
    background = SleekBackground,
    onBackground = SleekCharcoal,
    surface = SleekSurface,
    onSurface = SleekCharcoal,
    surfaceVariant = SleekSurfaceVariant,
    onSurfaceVariant = SleekGrayDark,
    outline = SleekOutline,
    error = SleekError,
    onError = SleekSurface
)

@Composable
fun RehanMartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Disable dynamic colors to enforce the strict professional branding of REHAN MART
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

// Retain alias for any boilerplate files
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    RehanMartTheme(darkTheme = darkTheme, content = content)
}
