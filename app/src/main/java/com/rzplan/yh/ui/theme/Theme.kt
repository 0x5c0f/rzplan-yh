package com.rzplan.yh.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = Surface,
    primaryContainer = BlueLight,
    onPrimaryContainer = BlueDark,
    secondary = Accent,
    onSecondary = Surface,
    secondaryContainer = BlueLight,
    onSecondaryContainer = BlueDark,
    tertiary = BlueDark,
    onTertiary = Surface,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = BlueLight,
    onSurfaceVariant = TextSecondary,
    outline = Divider,
    outlineVariant = Divider
)

@Composable
fun YhTheme(fontScale: Float = 1f, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = scaledTypography(fontScale),
        content = content
    )
}
