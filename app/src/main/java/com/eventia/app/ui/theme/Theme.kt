package com.eventia.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF1B3A5C)
private val NavyLight = Color(0xFFA9C7EA)
private val SkyContainer = Color(0xFFD6E6F5)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = SkyContainer,
    onPrimaryContainer = Color(0xFF0E2238),
    secondary = Color(0xFF3D6A8E),
    secondaryContainer = Color(0xFFE3EDF6),
    onSecondaryContainer = Color(0xFF14324A),
    tertiary = Color(0xFF2E7D5B),
    tertiaryContainer = Color(0xFFD5F0E2),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFBE3E1),
    background = Color(0xFFF8FAFC),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9EEF4),
    onSurfaceVariant = Color(0xFF44505E),
)

private val DarkColors = darkColorScheme(
    primary = NavyLight,
    onPrimary = Color(0xFF0E2238),
    primaryContainer = Color(0xFF29496B),
    onPrimaryContainer = Color(0xFFD6E6F5),
    secondary = Color(0xFFA8C8E4),
    tertiary = Color(0xFF8CD5B1),
    tertiaryContainer = Color(0xFF1F5A40),
)

@Composable
fun EventiaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
