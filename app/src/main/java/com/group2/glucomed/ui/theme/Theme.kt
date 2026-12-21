package com.group2.glucomed.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SlateBackground = Slate50

private val GlucoMedColorScheme = lightColorScheme(
    primary = TealMedisPrimary,
    onPrimary = Color.White,
    primaryContainer = TealMedisContainer,
    onPrimaryContainer = TealMedisPrimary,
    secondary = Teal700,
    onSecondary = Color.White,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate300,
    outlineVariant = Slate200,
    error = MerahKritis,
    onError = Color.White
)

@Composable
fun GlucoMedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlucoMedColorScheme,
        typography = Typography,
        content = content
    )
}
