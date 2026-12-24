package com.example.roomit.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = RoomitBrown, onPrimary = RoomitWhite,
    primaryContainer = RoomitYellow, onPrimaryContainer = RoomitBrown,
    secondary = RoomitBrown, onSecondary = RoomitWhite,
    secondaryContainer = RoomitCream, onSecondaryContainer = RoomitBrown,
    tertiary = RoomitBrown, onTertiary = RoomitWhite,
    tertiaryContainer = RoomitCaramel, onTertiaryContainer = RoomitInk,
    background = RoomitWhite, onBackground = RoomitGray900,
    surface = RoomitWhite, onSurface = RoomitGray900,
    surfaceVariant = RoomitGray100, onSurfaceVariant = RoomitGray600,
    surfaceContainerLowest = RoomitWhite, surfaceContainerLow = RoomitCream,
    surfaceContainer = RoomitGray100, surfaceContainerHigh = RoomitGray200,
    surfaceContainerHighest = RoomitGray200,
    surfaceDim = RoomitGray200, surfaceBright = RoomitWhite,
    outline = RoomitGray600, outlineVariant = RoomitGray200,
    inverseSurface = RoomitGray900, inverseOnSurface = RoomitCream,
    inversePrimary = RoomitYellow, surfaceTint = RoomitBrown,
    error = RoomitError, onError = RoomitWhite,
)

private val DarkColorScheme = darkColorScheme(
    primary = RoomitYellow, onPrimary = RoomitBrown,
    primaryContainer = RoomitYellow, onPrimaryContainer = RoomitBrown,
    secondary = RoomitCaramel, onSecondary = RoomitInk,
    secondaryContainer = RoomitBrown, onSecondaryContainer = RoomitCream,
    tertiary = RoomitCaramel, onTertiary = RoomitInk,
    tertiaryContainer = RoomitCaramel, onTertiaryContainer = RoomitInk,
    background = RoomitInk, onBackground = RoomitCream,
    surface = RoomitInk, onSurface = RoomitCream,
    surfaceVariant = RoomitCharcoal, onSurfaceVariant = RoomitGray200,
    surfaceContainerLowest = RoomitNight, surfaceContainerLow = RoomitGray900,
    surfaceContainer = RoomitGray900, surfaceContainerHigh = RoomitCharcoal,
    surfaceContainerHighest = RoomitStone,
    surfaceDim = RoomitNight, surfaceBright = RoomitCharcoal,
    outline = RoomitGray400, outlineVariant = RoomitStone,
    inverseSurface = RoomitCream, inverseOnSurface = RoomitGray900,
    inversePrimary = RoomitBrown, surfaceTint = RoomitCaramel,
)

@Composable
fun RoomitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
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
