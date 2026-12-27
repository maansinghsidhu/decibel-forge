package io.appfactory.decibelforge.ui.theme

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

private val LightColors =
    lightColorScheme(
        primary = LightSafetyOrange,
        onPrimary = Color.White,
        primaryContainer = LightSafetyOrangeContainer,
        onPrimaryContainer = LightOnSafetyOrangeContainer,
        secondary = LightAmber,
        onSecondary = Color.White,
        secondaryContainer = LightAmberContainer,
        onSecondaryContainer = LightOnAmberContainer,
        tertiary = LightSafeEmerald,
        onTertiary = Color.White,
        tertiaryContainer = LightSafeEmeraldContainer,
        onTertiaryContainer = LightOnSafeEmeraldContainer,
        error = LightAlertRed,
        onError = Color.White,
        errorContainer = LightAlertRedContainer,
        onErrorContainer = LightOnAlertRedContainer,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightBackground,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        surfaceContainerHighest = LightSurfaceVariant,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
    )

private val DarkColors =
    darkColorScheme(
        primary = SafetyOrange,
        onPrimary = DarkBackground,
        primaryContainer = SafetyOrangeDarkContainer,
        onPrimaryContainer = SafetyOrangeOnDarkContainer,
        secondary = PhosphorAmber,
        onSecondary = DarkBackground,
        secondaryContainer = PhosphorAmberDarkContainer,
        onSecondaryContainer = PhosphorAmberOnDarkContainer,
        tertiary = SafeEmerald,
        onTertiary = DarkBackground,
        tertiaryContainer = SafeEmeraldDarkContainer,
        onTertiaryContainer = SafeEmeraldOnDarkContainer,
        error = AlertRed,
        onError = DarkBackground,
        errorContainer = AlertRedDarkContainer,
        onErrorContainer = AlertRedOnDarkContainer,
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkBackground,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFF0D0F12),
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = DarkSurfaceVariant,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
    )

@Composable
fun DecibelForgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColors
            else -> LightColors
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DecibelTypography,
        shapes = DecibelShapes,
        content = content,
    )
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    DecibelForgeTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
