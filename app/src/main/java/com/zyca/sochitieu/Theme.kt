package com.zyca.sochitieu

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF0B0C10)
val Surf = Color(0xFF15171E)
val Surf2 = Color(0xFF1C1F28)
val Ink = Color(0xFFF2F3F7)
val Ink2 = Color(0xFF9BA1B0)
val Ink3 = Color(0xFF666C7C)
val Up = Color(0xFF4ADE80)
val Down = Color(0xFFFF7A59)
val Acc = Color(0xFF5B8DEF)
val Warm = Color(0xFFFFC14D)
val Line = Color(0x14FFFFFF)
val Line2 = Color(0x24FFFFFF)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ink,
            onPrimary = Bg,
            background = Bg,
            onBackground = Ink,
            surface = Surf,
            onSurface = Ink,
            surfaceVariant = Surf2,
            onSurfaceVariant = Ink2,
            error = Down,
            onError = Bg
        ),
        content = content
    )
}
