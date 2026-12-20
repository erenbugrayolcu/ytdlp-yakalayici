package com.eren.ytdlpyakalayici.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Kirmizi = Color(0xFFFF2E4D)
val Arka = Color(0xFF101015)
val Yuzey = Color(0xFF16161C)
val Yuzey2 = Color(0xFF22222B)
val Yazi = Color(0xFFECECF1)
val Soluk = Color(0xFF9B9BA8)
val Yesil = Color(0xFF3DDC84)
val HataRengi = Color(0xFFFF6B6B)

private val renkler = darkColorScheme(
    primary = Kirmizi,
    onPrimary = Color.White,
    secondary = Color(0xFF8B7CF6),
    background = Arka,
    onBackground = Yazi,
    surface = Yuzey,
    onSurface = Yazi,
    surfaceVariant = Yuzey2,
    onSurfaceVariant = Soluk,
    surfaceContainer = Yuzey,
    surfaceContainerHigh = Yuzey2,
    surfaceContainerLow = Yuzey,
    outline = Color(0xFF3A3A46),
    error = HataRengi,
)

@Composable
fun Tema(icerik: @Composable () -> Unit) {
    MaterialTheme(colorScheme = renkler, content = icerik)
}
