package com.viniciushc3.treino.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF22C55E)
val Blue = Color(0xFF38BDF8)
val Orange = Color(0xFFF59E0B)
val Red = Color(0xFFEF4444)

private val scheme = darkColorScheme(
    primary = Green,
    onPrimary = Color(0xFF052E14),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Blue,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Orange,
    background = Color(0xFF101214),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF101214),
    onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF1F2328),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainer = Color(0xFF181B1F),
    surfaceContainerHigh = Color(0xFF1F2328),
    surfaceContainerHighest = Color(0xFF262A30),
    surfaceContainerLow = Color(0xFF15181B),
    outline = Color(0xFF3F444B),
    outlineVariant = Color(0xFF2C3036),
    error = Red,
)

@Composable
fun TreinoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
