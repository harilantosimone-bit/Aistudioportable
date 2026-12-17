package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VibeDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = StudioVoid,
    primaryContainer = ColorTokens.PrimaryContainer,
    onPrimaryContainer = TextPrimary,
    secondary = IndigoAccent,
    onSecondary = StudioVoid,
    secondaryContainer = ColorTokens.SecondaryContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldTerminal,
    onTertiary = StudioVoid,
    background = StudioBackground,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = StudioSurfaceBorder,
    outlineVariant = ColorTokens.SubtleBorder,
    error = CoralError,
    onError = StudioVoid,
)

private object ColorTokens {
    val PrimaryContainer = androidx.compose.ui.graphics.Color(0xFF123645)
    val SecondaryContainer = androidx.compose.ui.graphics.Color(0xFF23294D)
    val SubtleBorder = androidx.compose.ui.graphics.Color(0xFF1E273B)
}

val VibeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun VibeStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VibeDarkColorScheme,
        typography = VibeTypography,
        shapes = VibeShapes,
        content = content,
    )
}
