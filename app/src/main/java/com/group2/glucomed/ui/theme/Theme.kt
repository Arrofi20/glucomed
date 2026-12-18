package com.group2.glucomed.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TealMedisPrimary = Color(0xFF0F4C5C)
val TealMedisContainer = Color(0xFFE6F2F5)
val SlateBackground = Color(0xFFF8FAFC)
val MerahKritis = Color(0xFFDC2626)
val AmberPerhatian = Color(0xFFD97706)
val BiruInformasi = Color(0xFF0284C7)

private val GlucoMedColorScheme = lightColorScheme(
    primary = TealMedisPrimary,
    onPrimary = Color.White,
    primaryContainer = TealMedisContainer,
    onPrimaryContainer = TealMedisPrimary,
    background = SlateBackground,
    surface = Color.White
)

@Composable
fun GlucoMedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlucoMedColorScheme,
        content = content
    )
}
