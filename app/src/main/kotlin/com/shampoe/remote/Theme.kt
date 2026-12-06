package com.shampoe.remote

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// A · Candy, from docs/UX.md.
val Bg = Color(0xFF120F22)
val Surface = Color(0xFF1D1934)
val Surface2 = Color(0xFF2A2547)
val Ink = Color.White
val Muted = Color(0xFFA9A3CC)
val TileMuted = Color.White.copy(alpha = 0.78f)
val ChipBg = Color.White.copy(alpha = 0.2f)
val Accent = Color(0xFFFF4FA3)
val PowerRed = Color(0xFFFF3B5C)
val MtaRed = Color(0xFFEE352E)
val Warning = Color(0xFFFFD27A)

// Each kind of thing has one color everywhere.
val SubwayColors = listOf(Color(0xFFFF4B5C), Color(0xFFFF8A3D))
val BikeColors = listOf(Color(0xFF3B6CFF), Color(0xFF22D3EE))
val TvColors = listOf(Color(0xFF8B5CF6), Color(0xFFEC4899))
val LightsColors = listOf(Color(0xFFF59E0B), Color(0xFFEF4499))
val WifiColors = listOf(Color(0xFF10B981), Color(0xFF06B6D4))
val MusicColors = listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFF97316))

// 135 degrees: top left to bottom right.
fun gradient(colors: List<Color>) = Brush.linearGradient(colors, start = Offset.Zero, end = Offset.Infinite)

data class AppStyle(val background: Color, val text: Color, val mark: String)

// Brand color and a lettermark, never the real logo.
fun appStyle(label: String) = when (label) {
    "Spotify" -> AppStyle(Color(0xFF1DB954), Color.Black, "S")
    "Netflix" -> AppStyle(Color.Black, Color(0xFFE50914), "N")
    "YouTube" -> AppStyle(Color(0xFFFF0000), Color.White, "Y")
    "YouTube TV" -> AppStyle(Color.White, Color(0xFFFF0000), "YT")
    "Prime Video" -> AppStyle(Color(0xFF00A8E1), Color.White, "P")
    "Hulu" -> AppStyle(Color(0xFF1CE783), Color.Black, "H")
    else -> AppStyle(Surface2, Ink, label.take(1))
}
