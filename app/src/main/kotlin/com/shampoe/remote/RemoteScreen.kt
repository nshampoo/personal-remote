package com.shampoe.remote

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Alert
import com.shampoe.remote.core.Arrival
import com.shampoe.remote.core.Dock
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.SpotifySwitch
import com.shampoe.remote.core.SpotifyUser
import com.shampoe.remote.core.TvCommands
import com.shampoe.remote.core.TvKey
import com.shampoe.remote.core.minutesAway
import com.shampoe.remote.core.plainAlertText
import com.shampoe.remote.core.relevantAlerts
import com.shampoe.remote.core.upcoming
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val OFFLINE = "Can't reach the internet"
private const val SPOTIFY_FAILED = "Couldn't switch Spotify. Try again, or use the TV remote."
private const val TV_UNREACHABLE = "Can't reach the TV. If it shows a prompt, choose Always allow."

private enum class Overlay { Wifi, Alerts, Remote, Govee }

@Composable
fun RemoteScreen(tv: TvController, onClockLongPress: () -> Unit) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var arrivals by remember { mutableStateOf<List<Arrival>?>(null) }
    var docks by remember { mutableStateOf<List<Dock>?>(null) }
    var alerts by remember { mutableStateOf<List<Alert>>(emptyList()) }
    var subwayFailed by remember { mutableStateOf(false) }
    var bikesFailed by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var tvMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val spotifyMemory = remember { SpotifyMemory(context) }
    var spotifyLast by remember { mutableStateOf(spotifyMemory.last) }
    var spotifyAt by remember { mutableLongStateOf(spotifyMemory.switchedAt) }
    var spotifySwitchingTo by remember { mutableStateOf<SpotifyUser?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { fetchArrivals() }.onSuccess { arrivals = it }.also { subwayFailed = it.isFailure }
            delay(30_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { fetchAlerts() }.onSuccess { alerts = it }
            delay(120_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { fetchDocks() }.onSuccess { docks = it }.also { bikesFailed = it.isFailure }
            delay(60_000)
        }
    }

    val scope = rememberCoroutineScope()
    fun send(action: suspend () -> Unit) {
        scope.launch {
            tvMessage = runCatching { action() }.exceptionOrNull()?.let { TV_UNREACHABLE }
        }
    }
    fun key(k: TvKey) = send { tv.key(k) }
    val goveeClient = remember { GoveeClient() }
    val govee = { if (goveeClient.configured) overlay = Overlay.Govee else tvMessage = GOVEE_NOT_READY }

    val nowSeconds = nowMillis / 1000
    val spotifyKnown = SpotifySwitch.known(spotifyLast, spotifyAt, nowSeconds)
    fun pickSpotify(user: SpotifyUser) {
        if (user == spotifyKnown) return
        spotifySwitchingTo = user
        scope.launch {
            val ok = runCatching { switchSpotify(tv, user, context.cacheDir) }.isSuccess
            spotifyLast = if (ok) user else null
            spotifyAt = System.currentTimeMillis() / 1000
            spotifyMemory.save(spotifyLast, spotifyAt)
            tvMessage = if (ok) null else SPOTIFY_FAILED
            spotifySwitchingTo = null
        }
    }
    val ourAlerts = relevantAlerts(alerts, nowSeconds, Places.SUBWAY_ROUTES, Places.SUBWAY_STATION, "downtown", "uptown")

    Column(
        Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Clock(nowMillis, Modifier.weight(1f).pointerInput(Unit) { detectTapGestures(onLongPress = { onClockLongPress() }) })
            RemoteButton("Wi-Fi", Modifier.width(110.dp)) { overlay = Overlay.Wifi }
        }
        Subway(arrivals, ourAlerts.size, nowSeconds, subwayFailed) { overlay = Overlay.Alerts }
        Bikes(docks, bikesFailed)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("TV")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RemoteButton("Power", Modifier.weight(1f), PowerRed) { key(TvKey.Power) }
                RemoteButton("Vol -", Modifier.weight(1f)) { key(TvKey.VolumeDown) }
                RemoteButton("Vol +", Modifier.weight(1f)) { key(TvKey.VolumeUp) }
                GoveeKey(Modifier.weight(1f), govee)
            }
            SpotifyToggle(spotifyKnown, spotifySwitchingTo, Modifier.fillMaxWidth(), ::pickSpotify)
            if (spotifySwitchingTo != null) Text("Switching Spotify on the TV, about 20 seconds", color = Dim, fontSize = 15.sp)
            RemoteButton("Open remote", Modifier.fillMaxWidth()) { overlay = Overlay.Remote }
            tvMessage?.let { Text(it, color = AlertText, fontSize = 15.sp) }
        }
    }

    BackHandler(enabled = overlay != null) { overlay = null }
    when (overlay) {
        Overlay.Wifi -> WifiQrOverlay(onClose = { overlay = null })
        Overlay.Alerts -> AlertsOverlay(ourAlerts, onClose = { overlay = null })
        Overlay.Govee -> GoveePanel(goveeClient, onClose = { overlay = null })
        Overlay.Remote -> TvRemote(
            onKey = ::key,
            onPower = { key(TvKey.Power) },
            onApp = { app -> send { tv.run(TvCommands.launch(app)) } },
            onGovee = govee,
            error = tvMessage,
            onClose = { overlay = null },
        )
        null -> {}
    }
}

@Composable
private fun RemoteButton(label: String, modifier: Modifier, background: Color = Card, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(16.dp)).background(background).clickable(onClick = onClick).padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun Clock(nowMillis: Long, modifier: Modifier) {
    val date = Date(nowMillis)
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(SimpleDateFormat("h:mm", Locale.US).format(date), color = Color.White, fontSize = 60.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.width(16.dp))
        Text(SimpleDateFormat("EEE, MMM d", Locale.US).format(date), color = Dim, fontSize = 20.sp, modifier = Modifier.padding(bottom = 12.dp))
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Dim, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = modifier.padding(bottom = 10.dp))
}

@Composable
private fun Subway(arrivals: List<Arrival>?, alertCount: Int, nowSeconds: Long, failed: Boolean, onAlerts: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(Places.SUBWAY_LABEL, Modifier.weight(1f))
            if (alertCount > 0) AlertBadge(alertCount, onAlerts)
        }
        val next = arrivals?.let { upcoming(it, nowSeconds, limit = 4) }
        Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(20.dp)).padding(vertical = 16.dp, horizontal = 8.dp)) {
            when {
                next == null -> Text(if (failed) OFFLINE else "Loading", color = Dim, fontSize = 20.sp, modifier = Modifier.padding(start = 12.dp))
                next.isEmpty() -> Text("No trains right now", color = Dim, fontSize = 20.sp, modifier = Modifier.padding(start = 12.dp))
                else -> next.forEach { ArrivalCell(it, minutesAway(it, nowSeconds), Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AlertBadge(count: Int, onClick: () -> Unit) {
    Row(
        Modifier.padding(bottom = 8.dp).clip(RoundedCornerShape(50)).background(AlertBg).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(AlertText), contentAlignment = Alignment.Center) {
            Text("!", color = AlertBg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(6.dp))
        Text(if (count == 1) "1 alert" else "$count alerts", color = AlertText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AlertsOverlay(alerts: List<Alert>, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Background).clickable(onClick = onClose).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("1/2/3 alerts", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Tap anywhere to close", color = Dim, fontSize = 15.sp)
        alerts.forEach { alert ->
            Column(Modifier.fillMaxWidth().background(AlertBg, RoundedCornerShape(16.dp)).padding(16.dp)) {
                if (alert.type.isNotEmpty()) Text(alert.type, color = AlertText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(plainAlertText(alert.text), color = Color.White, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun ArrivalCell(arrival: Arrival, minutes: Long, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(42.dp).background(Red123, CircleShape), contentAlignment = Alignment.Center) {
            Text(arrival.route, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.size(6.dp))
        Text(if (minutes == 0L) "Now" else "$minutes min", color = Color.White, fontSize = 22.sp)
    }
}

@Composable
private fun Bikes(docks: List<Dock>?, failed: Boolean) {
    Column {
        SectionTitle("Citi Bike")
        if (docks == null) {
            Text(if (failed) OFFLINE else "Loading", color = Dim, fontSize = 22.sp)
            return
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            docks.forEach { DockCard(it, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DockCard(dock: Dock, modifier: Modifier) {
    Column(modifier.background(Card, RoundedCornerShape(20.dp)).padding(14.dp)) {
        Text(dock.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.size(8.dp))
        if (!dock.open) {
            Text("Closed", color = Dim, fontSize = 18.sp)
            return@Column
        }
        Row {
            Count(dock.classic, "bikes", Modifier.weight(1f))
            Count(dock.ebikes, "e-bikes", Modifier.weight(1f))
            Count(dock.openDocks, "docks", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Count(n: Int, label: String, modifier: Modifier) {
    Column(modifier) {
        Text("$n", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = Dim, fontSize = 13.sp)
    }
}
