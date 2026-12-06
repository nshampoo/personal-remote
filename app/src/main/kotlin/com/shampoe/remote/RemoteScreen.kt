package com.shampoe.remote

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.PointerEventPass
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
import com.shampoe.remote.core.TvApp
import com.shampoe.remote.core.TvCommands
import com.shampoe.remote.core.TvKey
import com.shampoe.remote.core.relevantAlerts
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private const val SPOTIFY_FAILED = "Couldn't switch Spotify. Try again."
private const val TV_UNREACHABLE = "Can't reach the TV"
private const val GOVEE_NOT_READY = "Lights aren't set up: add govee.apiKey"
private const val IDLE_MILLIS = 60_000L

enum class Tab { Home, Remote, Apps }
private enum class Overlay { Wifi, Alerts, Lights, Subway, Bikes }

// Everything the Home tab shows.
data class HomeData(
    val nowMillis: Long,
    val arrivals: List<Arrival>?,
    val subwayFailed: Boolean,
    val alerts: List<Alert>,
    val docks: List<Dock>?,
    val bikesFailed: Boolean,
    val spotifyShown: SpotifyUser?,
    val spotifySwitching: Boolean,
)

// What the tabs can ask the TV and lights to do.
class Actions(
    val key: (TvKey) -> Unit,
    val app: (TvApp) -> Unit,
    val spotify: (SpotifyUser) -> Unit,
    val lights: () -> Unit,
    val wifi: () -> Unit,
    val alerts: () -> Unit,
    val subway: () -> Unit,
    val bikes: () -> Unit,
    val unlock: () -> Unit,
)

@Composable
fun RemoteScreen(tv: TvController, volumeKeys: Flow<TvKey>, onClockLongPress: () -> Unit) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var arrivals by remember { mutableStateOf<List<Arrival>?>(null) }
    var docks by remember { mutableStateOf<List<Dock>?>(null) }
    var alerts by remember { mutableStateOf<List<Alert>>(emptyList()) }
    var subwayFailed by remember { mutableStateOf(false) }
    var bikesFailed by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(Tab.Home) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var lastTouch by remember { mutableLongStateOf(System.currentTimeMillis()) }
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
    // Back to Home after a minute untouched.
    LaunchedEffect(lastTouch) {
        delay(IDLE_MILLIS)
        tab = Tab.Home
        overlay = null
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(6_000)
            message = null
        }
    }

    val scope = rememberCoroutineScope()
    fun send(action: suspend () -> Unit) {
        scope.launch {
            runCatching { action() }.onFailure { message = TV_UNREACHABLE }
        }
    }
    LaunchedEffect(Unit) {
        volumeKeys.collect { k -> runCatching { tv.key(k) }.onFailure { message = TV_UNREACHABLE } }
    }
    val goveeClient = remember { GoveeClient() }

    val nowSeconds = nowMillis / 1000
    val spotifyKnown = SpotifySwitch.known(spotifyLast, spotifyAt, nowSeconds)
    fun pickSpotify(user: SpotifyUser) {
        if (user == spotifyKnown || spotifySwitchingTo != null) return
        spotifySwitchingTo = user
        scope.launch {
            val ok = runCatching { switchSpotify(tv, user, context.cacheDir) }.isSuccess
            spotifyLast = if (ok) user else null
            spotifyAt = System.currentTimeMillis() / 1000
            spotifyMemory.save(spotifyLast, spotifyAt)
            if (!ok) message = SPOTIFY_FAILED
            spotifySwitchingTo = null
        }
    }
    val ourAlerts = relevantAlerts(alerts, nowSeconds, Places.SUBWAY_ROUTES, Places.SUBWAY_STATION, "downtown", "uptown")

    val actions = Actions(
        key = { k -> send { tv.key(k) } },
        app = { app -> send { tv.run(TvCommands.launch(app)) } },
        spotify = ::pickSpotify,
        lights = { if (goveeClient.configured) overlay = Overlay.Lights else message = GOVEE_NOT_READY },
        wifi = { overlay = Overlay.Wifi },
        alerts = { overlay = Overlay.Alerts },
        subway = { overlay = Overlay.Subway },
        bikes = { overlay = Overlay.Bikes },
        unlock = onClockLongPress,
    )
    val home = HomeData(
        nowMillis, arrivals, subwayFailed, ourAlerts, docks, bikesFailed,
        spotifyShown = spotifySwitchingTo ?: spotifyKnown, spotifySwitching = spotifySwitchingTo != null,
    )

    Box(
        Modifier.fillMaxSize().background(Bg).pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial)
                    lastTouch = System.currentTimeMillis()
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            Crossfade(tab, Modifier.weight(1f), animationSpec = tween(150), label = "tab") {
                when (it) {
                    Tab.Home -> HomeTab(home, actions)
                    Tab.Remote -> RemoteTab(actions)
                    Tab.Apps -> AppsTab(actions)
                }
            }
            TabBar(tab) { tab = it }
        }

        AnimatedVisibility(
            message != null,
            Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp, start = 18.dp, end = 18.dp),
            enter = fadeIn(), exit = fadeOut(),
        ) {
            Text(
                message.orEmpty(), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().background(Surface2, RoundedCornerShape(18.dp)).padding(16.dp),
            )
        }

        Sheet(overlay == Overlay.Alerts, onClose = { overlay = null }) { AlertsSheet(ourAlerts) }
        // The map's cards open the full tiles.
        Sheet(overlay == Overlay.Subway, onClose = { overlay = null }) {
            SubwayTile(arrivals, subwayFailed, ourAlerts.size, nowSeconds) { overlay = Overlay.Alerts }
        }
        Sheet(overlay == Overlay.Bikes, onClose = { overlay = null }) { BikeTiles(docks, bikesFailed) }
        Sheet(overlay == Overlay.Lights, onClose = { overlay = null }) { LightsSheet(goveeClient) }
        AnimatedVisibility(overlay == Overlay.Wifi, enter = fadeIn(), exit = fadeOut()) {
            WifiQrOverlay(onClose = { overlay = null })
        }
    }
    BackHandler(enabled = overlay != null || tab != Tab.Home) {
        if (overlay != null) overlay = null else tab = Tab.Home
    }
}

@Composable
private fun TabBar(current: Tab, onPick: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(84.dp).background(Surface).padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (t in Tab.entries) {
            val on = t == current
            Column(
                Modifier.width(92.dp).press(RoundedCornerShape(18.dp)) { onPick(t) }
                    .background(if (on) Surface2 else Bg.copy(alpha = 0f)).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val glyph = when (t) {
                    Tab.Home -> Glyph.Home
                    Tab.Remote -> Glyph.Tv
                    Tab.Apps -> Glyph.Grid
                }
                GlyphIcon(glyph, if (on) Accent else Muted)
                Text(t.name, color = if (on) Ink else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
