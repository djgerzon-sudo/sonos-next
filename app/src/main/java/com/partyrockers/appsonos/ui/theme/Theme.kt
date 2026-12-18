package com.partyrockers.appsonos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SonosNextDark = darkColorScheme(
    primary = Color(0xFF48D7E8),
    onPrimary = Color(0xFF06131B),
    secondary = Color(0xFF5795FF),
    tertiary = Color(0xFF9B8CFF),
    background = Color(0xFF080B12),
    surface = Color(0xFF111824),
    surfaceVariant = Color(0xFF1B2736),
    onBackground = Color(0xFFF4F7FB),
    onSurface = Color(0xFFF4F7FB),
    onSurfaceVariant = Color(0xFF91A0B5),
    error = Color(0xFFFF647C),
)

@Composable
fun AppSonosTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SonosNextDark,
        content = content,
    )
}
