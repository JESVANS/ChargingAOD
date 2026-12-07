package com.example.chargingaod.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

private val DarkColorScheme = ColorScheme(
    primary = Color(0xFF7DD3FC),
    primaryDim = Color(0xFF38BDF8),
    primaryContainer = Color(0xFF0E344A),
    onPrimary = Color(0xFF041C29),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF6EE7B7),
    secondaryDim = Color(0xFF34D399),
    secondaryContainer = Color(0xFF103328),
    onSecondary = Color(0xFF052118),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFDBA74),
    tertiaryDim = Color(0xFFFB923C),
    tertiaryContainer = Color(0xFF3D220D),
    onTertiary = Color(0xFF261304),
    onTertiaryContainer = Color(0xFFFFEDD5),
    surfaceContainerLow = Color(0xFF11141A),
    surfaceContainer = Color(0xFF181C24),
    surfaceContainerHigh = Color(0xFF222834),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF27303F),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    error = Color(0xFFF87171),
    errorDim = Color(0xFFEF4444),
    errorContainer = Color(0xFF45161B),
    onError = Color(0xFF2B0609),
    onErrorContainer = Color(0xFFFEE2E2),
)

@Composable
fun ChargingAODTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content,
    )
}
