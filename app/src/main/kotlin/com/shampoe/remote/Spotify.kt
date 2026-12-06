package com.shampoe.remote

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.SpotifySwitch
import com.shampoe.remote.core.SpotifyUser
import kotlinx.coroutines.delay
import java.io.File

private val SpotifyGreen = Color(0xFF1DB954)

// Restarts Spotify on the TV so it's on its home screen, opens the account picker, reads who is
// signed in from a screenshot, and picks `wanted`. Takes about 20 s.
suspend fun switchSpotify(tv: TvController, wanted: SpotifyUser, cacheDir: File) {
    tv.run("am force-stop ${Places.SPOTIFY_PACKAGE}; am start -n ${Places.SPOTIFY_PACKAGE}/.SpotifyTVActivity")
    delay(10_000)
    for (k in SpotifySwitch.TO_PICKER) tv.key(k)
    delay(2_000)
    val shot = File(cacheDir, "tv.png")
    tv.screenshot(shot)
    val bitmap = BitmapFactory.decodeFile(shot.path) ?: error("No screenshot")
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val current = SpotifySwitch.currentUser(bitmap.width, bitmap.height, pixels) ?: error("Picker not found")
    for (k in SpotifySwitch.pickKeys(current, wanted)) tv.key(k)
}

// Remembers who we last switched to and when, across app restarts.
class SpotifyMemory(context: Context) {
    private val prefs = context.getSharedPreferences("spotify", Context.MODE_PRIVATE)
    val last get() = prefs.getString("user", null)?.let { name -> SpotifyUser.entries.find { it.name == name } }
    val switchedAt get() = prefs.getLong("at", 0)
    fun save(user: SpotifyUser?, atSeconds: Long) = prefs.edit().putString("user", user?.name).putLong("at", atSeconds).apply()
}

// Looks like a switch. With nobody highlighted, a "?" sits in the middle: we don't know who's on.
@Composable
fun SpotifyToggle(known: SpotifyUser?, switchingTo: SpotifyUser?, modifier: Modifier, onPick: (SpotifyUser) -> Unit) {
    val shown = switchingTo ?: known
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Card).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Side(SpotifyUser.Shampoe, shown, switchingTo, onPick)
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (shown == null) Text("?", color = Dim, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Side(SpotifyUser.Isabel, shown, switchingTo, onPick)
    }
}

@Composable
private fun RowScope.Side(
    user: SpotifyUser, shown: SpotifyUser?, switchingTo: SpotifyUser?, onPick: (SpotifyUser) -> Unit,
) {
    val on = user == shown
    val label = if (user == switchingTo) "${user.name}..." else user.name
    Box(
        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) SpotifyGreen else Color.Transparent)
            .clickable(enabled = switchingTo == null) { onPick(user) }.padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (on) Color.Black else Dim, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
