package com.shampoe.remote

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Alert
import com.shampoe.remote.core.Arrival
import com.shampoe.remote.core.Dock
import com.shampoe.remote.core.SpotifyUser
import com.shampoe.remote.core.TvKey
import com.shampoe.remote.core.minutesAway
import com.shampoe.remote.core.plainAlertText
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.upcomingOn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val OFFLINE = "Offline"

@Composable
fun HomeTab(data: HomeData, actions: Actions) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 30.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val context = LocalContext.current
        val prefs = remember { context.getSharedPreferences("home", Context.MODE_PRIVATE) }
        var map by remember { mutableStateOf(prefs.getBoolean("map", false)) }
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
            Clock(data.nowMillis, Modifier.weight(1f).press(RoundedCornerShape(12.dp), onLongClick = actions.unlock) {})
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LayoutSwitch(map) { map = it; prefs.edit().putBoolean("map", it).apply() }
            Row(
                Modifier.press(RoundedCornerShape(20.dp), onClick = actions.wifi).background(gradient(WifiColors))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlyphIcon(Glyph.Qr, Ink)
                Text("Wi-Fi", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            }
        }
        if (map) {
            MapTile(data.arrivals, data.docks, data.alerts.size, data.nowMillis / 1000, actions.alerts)
        } else {
            SubwayTile(data.arrivals, data.subwayFailed, data.alerts.size, data.nowMillis / 1000, actions.alerts)
            BikeTiles(data.docks, data.bikesFailed)
        }
        SpotifyTile(data.spotifyShown, data.spotifySwitching, actions.spotify)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val k = Modifier.weight(1f).height(64.dp)
            Key(k, solid(PowerRed), onClick = { actions.key(TvKey.Power) }) { GlyphIcon(Glyph.Power, Ink) }
            Key(k, onClick = { actions.key(TvKey.VolumeDown) }) { GlyphIcon(Glyph.Minus, Ink) }
            Key(k, onClick = { actions.key(TvKey.VolumeUp) }) { GlyphIcon(Glyph.Plus, Ink) }
            Key(k, gradient(LightsColors), onClick = actions.lights) { GlyphIcon(Glyph.Bulb, Ink) }
        }
    }
}

// A/B test: the subway and bike tiles, or one map with pins.
@Composable
private fun LayoutSwitch(map: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.background(Surface, CircleShape).padding(3.dp)) {
        for ((label, value) in listOf("Tiles" to false, "Map" to true)) {
            val on = map == value
            Box(
                Modifier.press(CircleShape) { onChange(value) }.background(if (on) Surface2 else Color.Transparent)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(label, color = if (on) Ink else Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Clock(nowMillis: Long, modifier: Modifier) {
    val date = Date(nowMillis)
    Column(modifier) {
        Text(SimpleDateFormat("h:mm", Locale.US).format(date), style = big(64.sp, FontWeight.Light))
        Text(SimpleDateFormat("EEEE, MMMM d", Locale.US).format(date), color = Muted, fontSize = 18.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

private fun minutesText(m: Long) = if (m <= 0) "Now" else "$m min"

@Composable
private fun SubwayTile(arrivals: List<Arrival>?, failed: Boolean, alertCount: Int, nowSeconds: Long, onAlerts: () -> Unit) {
    Tile(SubwayColors, Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            Label("72 St · Downtown", modifier = Modifier.weight(1f))
            if (alertCount > 0) {
                Chip(Modifier.press(CircleShape, onClick = onAlerts)) {
                    GlyphIcon(Glyph.Alert, Ink, 16.dp)
                    Text(if (alertCount == 1) "1 alert" else "$alertCount alerts", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        when {
            arrivals == null -> TileMessage(if (failed) OFFLINE else "Loading")
            else -> {
                ServiceRow("Local", upcomingOn(arrivals, Places.SUBWAY_LOCAL, nowSeconds), nowSeconds)
                Box(Modifier.fillMaxWidth().height(1.dp).background(ChipBg))
                ServiceRow("Express", upcomingOn(arrivals, Places.SUBWAY_EXPRESS, nowSeconds), nowSeconds)
            }
        }
    }
}

// The next train on one service big, the two after it as chips.
@Composable
private fun ServiceRow(label: String, next: List<Arrival>, nowSeconds: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val first = next.firstOrNull()
        if (first == null) {
            Text("No $label trains", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            return@Row
        }
        RouteBullet(first.route, 52, ring = true)
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            val m = minutesAway(first, nowSeconds)
            Row(verticalAlignment = Alignment.Bottom) {
                Rolling(if (m <= 0) "Now" else "$m", big(44.sp))
                if (m > 0) Text(" min", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 3.dp))
            }
            Text(label, color = TileMuted, fontSize = 15.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
            for (a in next.drop(1)) {
                Chip(horizontal = 6, vertical = 4) {
                    RouteBullet(a.route, 24)
                    Text(minutesText(minutesAway(a, nowSeconds)), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.TileMessage(text: String) =
    Text(text, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 18.dp))

@Composable
private fun BikeTiles(docks: List<Dock>?, failed: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (docks.isNullOrEmpty()) {
            Tile(BikeColors, Modifier.weight(1f), padding = 16) {
                Label("Citi Bike")
                TileMessage(if (failed) OFFLINE else "Loading")
            }
            return@Row
        }
        for (d in docks) {
            Tile(BikeColors, Modifier.weight(1f), padding = 16, blob = Alignment.BottomEnd) {
                Label(d.name)
                if (!d.open) {
                    TileMessage("Closed")
                    return@Tile
                }
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlyphIcon(Glyph.Bolt, Ink, 30.dp)
                    Rolling("${d.ebikes}", big(44.sp))
                }
                Text("e-bikes", color = TileMuted, fontSize = 14.sp)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${d.classic} bikes", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("${d.openDocks} docks", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// Who is signed in to Spotify on the TV. Two sides like a switch; "?" when we don't know.
@Composable
private fun SpotifyTile(shown: SpotifyUser?, switching: Boolean, onPick: (SpotifyUser) -> Unit) {
    Tile(MusicColors, Modifier.fillMaxWidth(), padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SPOTIFY ON TV", color = TileMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(if (switching) "Switching, about 20 s" else "", color = TileMuted, fontSize = 13.sp)
        }
        Row(
            Modifier.padding(top = 10.dp).fillMaxWidth().background(Color.Black.copy(alpha = 0.18f), CircleShape).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((i, user) in SpotifyUser.entries.withIndex()) {
                if (i == 1) {
                    Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                        if (shown == null) Text("?", color = TileMuted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
                val on = user == shown
                Box(
                    Modifier.weight(1f).height(52.dp).press(CircleShape) { if (!switching) onPick(user) }
                        .background(if (on) Color.White else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    val label = if (on && switching) "${user.name}..." else user.name
                    Text(label, color = if (on) Color(0xFF1D1530) else Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ColumnScope.AlertsSheet(alerts: List<Alert>) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in listOf("1", "2", "3")) RouteBullet(r, 28)
        Text("Service alerts", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
    }
    Text("Affecting 72 St right now", color = Muted, fontSize = 15.sp)
    if (alerts.isEmpty()) Text("Nothing right now", color = Ink, fontSize = 19.sp)
    for ((i, alert) in alerts.withIndex()) {
        val body: @Composable ColumnScope.() -> Unit = {
            if (alert.type.isNotEmpty()) {
                Chip(Modifier.padding(bottom = 10.dp)) {
                    Text(alert.type, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(plainAlertText(alert.text), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Medium, lineHeight = 26.sp)
        }
        if (i == 0) {
            Tile(SubwayColors, Modifier.fillMaxWidth(), content = body)
        } else {
            Column(Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(28.dp)).padding(18.dp), content = body)
        }
    }
    Text("Swipe down or tap outside to close", color = Muted, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
}
