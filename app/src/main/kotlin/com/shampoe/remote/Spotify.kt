package com.shampoe.remote

import android.content.Context
import android.graphics.BitmapFactory
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.SpotifySwitch
import com.shampoe.remote.core.SpotifyUser
import com.shampoe.remote.core.TvKey
import kotlinx.coroutines.delay
import java.io.File

// Restarts Spotify on the TV so it's on its home screen, opens the account picker, reads who is
// signed in from a screenshot, and picks `wanted`. Takes about 20 s.
suspend fun switchSpotify(tv: TvController, wanted: SpotifyUser, cacheDir: File) {
    tv.run("am force-stop ${Places.SPOTIFY_PACKAGE}; am start -n ${Places.SPOTIFY_PACKAGE}/.SpotifyTVActivity")
    delay(10_000)
    pressSlowly(tv, SpotifySwitch.TO_PICKER)
    delay(2_000)
    val shot = File(cacheDir, "tv.png")
    tv.screenshot(shot)
    val bitmap = BitmapFactory.decodeFile(shot.path) ?: error("No screenshot")
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val current = SpotifySwitch.currentUser(bitmap.width, bitmap.height, pixels) ?: error("Picker not found")
    pressSlowly(tv, SpotifySwitch.pickKeys(current, wanted))
}

// Spotify's UI is a web view; keep the gap between presses the old `sendevent` path had.
private suspend fun pressSlowly(tv: TvController, keys: List<TvKey>) {
    for (k in keys) {
        tv.key(k)
        delay(400)
    }
}

// Remembers who we last switched to and when, across app restarts.
class SpotifyMemory(context: Context) {
    private val prefs = context.getSharedPreferences("spotify", Context.MODE_PRIVATE)
    val last get() = prefs.getString("user", null)?.let { name -> SpotifyUser.entries.find { it.name == name } }
    val switchedAt get() = prefs.getLong("at", 0)
    fun save(user: SpotifyUser?, atSeconds: Long) = prefs.edit().putString("user", user?.name).putLong("at", atSeconds).apply()
}
