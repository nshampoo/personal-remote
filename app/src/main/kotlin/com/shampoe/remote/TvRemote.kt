package com.shampoe.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.TvKey

@Composable
fun RemoteTab(actions: Actions) {
    val key = actions.key
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Remote", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Key(Modifier.size(60.dp), solid(PowerRed), CircleShape, onClick = { key(TvKey.Power) }) { GlyphIcon(Glyph.Power, Ink) }
        }
        Row(
            Modifier.fillMaxWidth().press(RoundedCornerShape(22.dp), onClick = actions.lights).background(gradient(LightsColors))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlyphIcon(Glyph.Bulb, Ink)
            Text("TV lights", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        DPad(key, Modifier.align(Alignment.CenterHorizontally))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in listOf(
                listOf(Glyph.Back to TvKey.Back, Glyph.Home to TvKey.Home, Glyph.Menu to TvKey.Menu),
                listOf(Glyph.Rewind to TvKey.Rewind, Glyph.PlayPause to TvKey.PlayPause, Glyph.FastForward to TvKey.FastForward),
            )) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for ((glyph, k) in row) {
                        val play = k == TvKey.PlayPause
                        Key(Modifier.weight(1f).height(58.dp), solid(if (play) Ink else Surface2), onClick = { key(k) }) {
                            GlyphIcon(glyph, if (play) Bg else Ink)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).height(62.dp).background(Surface2, CircleShape), verticalAlignment = Alignment.CenterVertically) {
                Key(Modifier.weight(1f).fillMaxSize(), shape = CircleShape, onClick = { key(TvKey.VolumeDown) }) { GlyphIcon(Glyph.Minus, Ink) }
                Text("VOL", color = Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Key(Modifier.weight(1f).fillMaxSize(), shape = CircleShape, onClick = { key(TvKey.VolumeUp) }) { GlyphIcon(Glyph.Plus, Ink) }
            }
            Key(Modifier.size(62.dp), shape = CircleShape, onClick = { key(TvKey.Mute) }) { GlyphIcon(Glyph.Mute, Ink) }
        }
    }
}

// A ring in the TV color with four arrow zones and a solid OK in the middle.
@Composable
private fun DPad(key: (TvKey) -> Unit, modifier: Modifier) {
    Box(modifier.size(270.dp).background(gradient(TvColors), CircleShape).padding(6.dp)) {
        Box(Modifier.fillMaxSize().background(Surface, CircleShape)) {
            for ((glyph, k, align) in listOf(
                Triple(Glyph.Up, TvKey.Up, Alignment.TopCenter),
                Triple(Glyph.Down, TvKey.Down, Alignment.BottomCenter),
                Triple(Glyph.Left, TvKey.Left, Alignment.CenterStart),
                Triple(Glyph.Right, TvKey.Right, Alignment.CenterEnd),
            )) {
                Key(Modifier.size(84.dp).align(align), solid(Color.Transparent), CircleShape, onClick = { key(k) }) {
                    GlyphIcon(glyph, Muted, 30.dp)
                }
            }
            Key(Modifier.size(102.dp).align(Alignment.Center), gradient(TvColors), CircleShape, onClick = { key(TvKey.Select) }) {
                Text("OK", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AppsTab(actions: Actions) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Apps", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
        for (row in Places.TV_APPS.chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (app in row) {
                    val style = appStyle(app.label)
                    val light = style.background == Color.White
                    Column(
                        Modifier.weight(1f).height(104.dp).press(RoundedCornerShape(24.dp)) { actions.app(app) }
                            .background(style.background)
                            .then(if (light) Modifier.border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(24.dp)) else Modifier)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(style.mark, color = style.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
                        Text(
                            app.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            color = if (light) Color(0xFF222222) else if (style.text == Color.Black) Color.Black else Color.White,
                        )
                    }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
