package com.unsa.busunsa.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

@Composable
fun BusUNSATheme(
    darkTheme: Boolean,
    highContrast: Boolean,
    textScale: Float,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFA5A8FF), onPrimary = Color(0xFF0B0B6B),
            background = Color(0xFF121214), surface = Color(0xFF1C1C21),
            onBackground = Color(0xFFEDEDF2), onSurface = Color(0xFFEDEDF2),
            onSurfaceVariant = Color(0xFFB8B9C4),
            outline = if (highContrast) Color.White else Color(0xFF45464F),
            primaryContainer = Color(0xFF2A2A5A), onPrimaryContainer = Color(0xFFE3E3FF)
        )
    } else {
        lightColorScheme(
            primary = BlueUnsa, onPrimary = Color.White,
            background = AppBg, surface = Color.White,
            onBackground = Ink, onSurface = Ink,
            onSurfaceVariant = Color(0xFF5F6170),
            outline = if (highContrast) Color.Black else Outline,
            primaryContainer = Lavender, onPrimaryContainer = BlueUnsa
        )
    }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, textScale)) {
        MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
    }
}
