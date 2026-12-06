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
val TileMuted = Color.White.copy(alpha = 0.9f)
val ChipBg = Color.White.copy(alpha = 0.2f)
val Accent = Color(0xFFFF4FA3)
val PowerRed = Color(0xFFE11D48)
val MtaRed = Color(0xFFEE352E)
val Warning = Color(0xFFFFD27A)

// Each kind of thing has one color everywhere. Every stop keeps white text at 4.5:1 or better.
val SubwayColors = listOf(Color(0xFFE11D48), Color(0xFFC2410C))
val BikeColors = listOf(Color(0xFF2563EB), Color(0xFF0E7490))
val TvColors = listOf(Color(0xFF7C3AED), Color(0xFFDB2777))
val LightsColors = listOf(Color(0xFFB45309), Color(0xFFDB2777))
val WifiColors = listOf(Color(0xFF047857), Color(0xFF0E7490))
val MusicColors = listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFC2410C))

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
    "Apple TV" -> AppStyle(Color(0xFF1C1C1E), Color.White, "tv")
    "Max" -> AppStyle(Color(0xFF002BE7), Color.White, "M")
    "Disney+" -> AppStyle(Color(0xFF113CCF), Color.White, "D+")
    "Peacock" -> AppStyle(Color.Black, Color.White, "P")
    "Paramount+" -> AppStyle(Color(0xFF0064FF), Color.White, "P+")
    "Fubo" -> AppStyle(Color(0xFFFA4616), Color.White, "f")
    "Fox Sports" -> AppStyle(Color(0xFF00205B), Color.White, "FS")
    "NBC Sports" -> AppStyle(Color(0xFF0089CF), Color.White, "NBC")
    "NBA" -> AppStyle(Color(0xFF1D428A), Color.White, "NBA")
    "MLB" -> AppStyle(Color(0xFF041E42), Color.White, "MLB")
    "NFL" -> AppStyle(Color(0xFF013369), Color.White, "NFL")
    "DAZN" -> AppStyle(Color(0xFF0C161C), Color(0xFFF8FC00), "D")
    "Twitch" -> AppStyle(Color(0xFF9146FF), Color.White, "T")
    "TikTok" -> AppStyle(Color.Black, Color.White, "TT")
    "Amazon Music" -> AppStyle(Color(0xFF25D1DA), Color.Black, "AM")
    "Steam Link" -> AppStyle(Color(0xFF1B2838), Color.White, "SL")
    else -> AppStyle(Surface2, Ink, label.take(1))
}
