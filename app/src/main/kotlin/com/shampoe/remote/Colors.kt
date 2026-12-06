package com.shampoe.remote

import androidx.compose.ui.graphics.Color

val Background = Color(0xFF0E0E10)
val Card = Color(0xFF1C1C20)
val Dim = Color(0xFF9A9AA2)
val Red123 = Color(0xFFEE352E)
val AlertBg = Color(0xFF3A2E12)
val AlertText = Color(0xFFFFD27A)
val PowerRed = Color(0xFFD7322B)

// Remote body and keys.
val RemoteBody = Color(0xFF26262B)
val RemoteBodyEdge = Color(0xFF34343A)
val Key = Color(0xFF3A3A41)
val KeyText = Color(0xFFE8E8EC)

data class AppStyle(val background: Color, val text: Color)

// Brand colors, like the app buttons on a real streaming remote.
fun appStyle(label: String) = when (label) {
    "Spotify" -> AppStyle(Color(0xFF1DB954), Color.Black)
    "Netflix" -> AppStyle(Color.Black, Color(0xFFE50914))
    "YouTube" -> AppStyle(Color(0xFFFF0000), Color.White)
    "YouTube TV" -> AppStyle(Color.White, Color(0xFFFF0000))
    "Prime Video" -> AppStyle(Color(0xFF00A8E1), Color.White)
    "Hulu" -> AppStyle(Color(0xFF1CE783), Color.Black)
    else -> AppStyle(Key, KeyText)
}
