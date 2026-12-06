package com.shampoe.remote

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.TvApp
import com.shampoe.remote.core.TvKey

@Composable
fun TvRemote(
    onKey: (TvKey) -> Unit,
    onPower: () -> Unit,
    onApp: (TvApp) -> Unit,
    onGovee: () -> Unit,
    error: String?,
    onClose: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Done",
            color = Dim,
            fontSize = 18.sp,
            modifier = Modifier.align(Alignment.Start).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClose).padding(12.dp),
        )
        Column(
            Modifier.width(320.dp)
                .background(RemoteBody, RoundedCornerShape(56.dp))
                .border(2.dp, RemoteBodyEdge, RoundedCornerShape(56.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RoundKey(Glyph.Power, onPower, background = PowerRed)
                RoundKey(Glyph.Mute, { onKey(TvKey.Mute) })
            }
            DPad(onKey)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundKey(Glyph.Back, { onKey(TvKey.Back) })
                RoundKey(Glyph.Home, { onKey(TvKey.Home) })
                RoundKey(Glyph.Menu, { onKey(TvKey.Menu) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundKey(Glyph.Rewind, { onKey(TvKey.Rewind) })
                RoundKey(Glyph.PlayPause, { onKey(TvKey.PlayPause) })
                RoundKey(Glyph.FastForward, { onKey(TvKey.FastForward) })
            }
            VolumeRocker(onKey)
            Places.TV_APPS.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { app -> AppKey(app, Modifier.weight(1f)) { onApp(app) } }
                }
            }
            GoveeKey(Modifier.fillMaxWidth(), onGovee)
        }
        error?.let { Text(it, color = AlertText, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp)) }
    }
}

// A key with a press buzz, like a physical button.
@Composable
private fun Pressable(
    shape: Shape,
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    Box(
        modifier.clip(shape).background(background).clickable {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun RoundKey(glyph: Glyph, onClick: () -> Unit, background: Color = Key, size: Dp = 60.dp) {
    Pressable(CircleShape, background, onClick, Modifier.size(size)) {
        GlyphIcon(glyph, KeyText)
    }
}

@Composable
private fun DPad(onKey: (TvKey) -> Unit) {
    Box(Modifier.size(232.dp).clip(CircleShape).background(Key)) {
        listOf(
            Triple(Glyph.Up, TvKey.Up, Alignment.TopCenter),
            Triple(Glyph.Down, TvKey.Down, Alignment.BottomCenter),
            Triple(Glyph.Left, TvKey.Left, Alignment.CenterStart),
            Triple(Glyph.Right, TvKey.Right, Alignment.CenterEnd),
        ).forEach { (glyph, key, align) ->
            Pressable(CircleShape, Color.Transparent, { onKey(key) }, Modifier.size(76.dp).align(align)) {
                GlyphIcon(glyph, KeyText, 30.dp)
            }
        }
        Pressable(CircleShape, RemoteBody, { onKey(TvKey.Select) }, Modifier.size(100.dp).align(Alignment.Center)) {
            Text("OK", color = KeyText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun VolumeRocker(onKey: (TvKey) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Key),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pressable(RoundedCornerShape(30.dp), Color.Transparent, { onKey(TvKey.VolumeDown) }, Modifier.weight(1f).fillMaxSize()) {
            GlyphIcon(Glyph.Minus, KeyText)
        }
        Text("VOL", color = Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Pressable(RoundedCornerShape(30.dp), Color.Transparent, { onKey(TvKey.VolumeUp) }, Modifier.weight(1f).fillMaxSize()) {
            GlyphIcon(Glyph.Plus, KeyText)
        }
    }
}

@Composable
private fun AppKey(app: TvApp, modifier: Modifier, onClick: () -> Unit) {
    val style = appStyle(app.label)
    Pressable(RoundedCornerShape(14.dp), style.background, onClick, modifier.height(48.dp)) {
        Text(app.label, color = style.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// Placeholder until Govee control is built: dimmed, with a red cross badge.
@Composable
fun GoveeKey(modifier: Modifier, onClick: () -> Unit) {
    Box(modifier) {
        Pressable(RoundedCornerShape(14.dp), Key, onClick, Modifier.fillMaxWidth().height(46.dp)) {
            Text("Govee", color = Dim, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Box(
            Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp).size(20.dp).clip(CircleShape).background(PowerRed),
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(Glyph.Cross, Color.White, 14.dp) }
    }
}

const val GOVEE_NOT_READY = "Govee lights aren't set up yet."
