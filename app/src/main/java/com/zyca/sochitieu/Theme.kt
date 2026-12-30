package com.zyca.sochitieu

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF07080B)
val S1 = Color(0xFF0F1116)
val S2 = Color(0xFF161922)
val S3 = Color(0xFF1E222D)
val HeroA = Color(0xFF1C2430)
val HeroB = Color(0xFF14161D)

val Ink = Color(0xFFF7F8FA)
val Ink2 = Color(0xFF99A1B3)
val Ink3 = Color(0xFF5C6478)

val Up = Color(0xFF34D399)
val Down = Color(0xFFFB7185)
val Acc = Color(0xFF60A5FA)
val Warm = Color(0xFFFBBF24)

val Line = Color(0x0FFFFFFF)
val Line2 = Color(0x1FFFFFFF)
val Line3 = Color(0x33FFFFFF)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ink,
            onPrimary = Bg,
            background = Bg,
            onBackground = Ink,
            surface = S1,
            onSurface = Ink,
            surfaceVariant = S2,
            onSurfaceVariant = Ink2,
            error = Down,
            onError = Bg
        ),
        content = content
    )
}
