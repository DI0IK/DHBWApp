package dev.dominikstahl.dhbwapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DhbwCrimsonDark,
    onPrimary = DhbwOnCrimsonDark,
    primaryContainer = DhbwCrimsonContainerDark,
    onPrimaryContainer = DhbwOnCrimsonContainerDark,
    secondary = DhbwSlateDark,
    onSecondary = DhbwOnSlateDark,
    secondaryContainer = DhbwSlateContainerDark,
    onSecondaryContainer = DhbwOnSlateContainerDark,
    tertiary = DhbwTealDark,
    onTertiary = DhbwOnTealDark,
    tertiaryContainer = DhbwTealContainerDark,
    onTertiaryContainer = DhbwOnTealContainerDark,
    background = DhbwDarkBackground,
    onBackground = DhbwDarkOnSurface,
    surface = DhbwDarkSurface,
    onSurface = DhbwDarkOnSurface,
    surfaceVariant = DhbwDarkSurfaceVariant,
    onSurfaceVariant = DhbwDarkOnSurfaceVariant,
    surfaceContainerLow = DhbwDarkSurfaceContainerLow,
    surfaceContainer = DhbwDarkSurfaceContainer,
    surfaceContainerHigh = DhbwDarkSurfaceContainerHigh,
    outline = DhbwDarkOutline,
    outlineVariant = DhbwDarkOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = DhbwCrimson,
    onPrimary = DhbwOnCrimson,
    primaryContainer = DhbwCrimsonContainer,
    onPrimaryContainer = DhbwOnCrimsonContainer,
    secondary = DhbwSlate,
    onSecondary = DhbwOnSlate,
    secondaryContainer = DhbwSlateContainer,
    onSecondaryContainer = DhbwOnSlateContainer,
    tertiary = DhbwTeal,
    onTertiary = DhbwOnTeal,
    tertiaryContainer = DhbwTealContainer,
    onTertiaryContainer = DhbwOnTealContainer,
    background = DhbwLightBackground,
    onBackground = DhbwLightOnSurface,
    surface = DhbwLightSurface,
    onSurface = DhbwLightOnSurface,
    surfaceVariant = DhbwLightSurfaceVariant,
    onSurfaceVariant = DhbwLightOnSurfaceVariant,
    surfaceContainerLow = DhbwLightSurfaceContainerLow,
    surfaceContainer = DhbwLightSurfaceContainer,
    surfaceContainerHigh = DhbwLightSurfaceContainerHigh,
    outline = DhbwLightOutline,
    outlineVariant = DhbwLightOutlineVariant,
)

object DhbwTheme {
    val colors: DhbwSemanticColors
        @Composable
        get() = LocalDhbwColors.current
}

@Composable
fun DhbwAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkDhbwSemanticColors else LightDhbwSemanticColors

    CompositionLocalProvider(LocalDhbwColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DhbwTypography,
            shapes = DhbwShapes,
            content = content,
        )
    }
}
