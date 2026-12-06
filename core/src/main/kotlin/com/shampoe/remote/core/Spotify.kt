package com.shampoe.remote.core

enum class SpotifyUser { Shampoe, Isabel }

// Switches the TV Spotify app's account through its "Who's listening?" picker.
object SpotifySwitch {
    // After this long someone may have switched on the TV itself, so we stop claiming to know.
    const val STALE_AFTER_SECONDS = 60 * 60L

    fun known(last: SpotifyUser?, switchedAt: Long, now: Long): SpotifyUser? =
        last?.takeIf { now - switchedAt < STALE_AFTER_SECONDS }

    // From Spotify's home screen up to the header, right to the avatar, and open the picker.
    val TO_PICKER = List(4) { TvKey.Up } + List(6) { TvKey.Right } + TvKey.Select

    // The picker lists the current account first, with focus on it.
    fun pickKeys(current: SpotifyUser, wanted: SpotifyUser) =
        if (current == wanted) listOf(TvKey.Select) else listOf(TvKey.Right, TvKey.Select)

    // The picker shows the current account's name in white under the first avatar. In a
    // 1920x1080 TV screenshot "Shampoe" is about 159 px wide and "Isabel" about 95 px.
    fun currentUser(width: Int, height: Int, argb: IntArray): SpotifyUser? {
        if (width != 1920 || height != 1080) return null
        var minX = Int.MAX_VALUE
        var maxX = -1
        for (y in 620 until 680) for (x in 500 until 1100) {
            val p = argb[y * width + x]
            val r = p shr 16 and 0xFF
            val g = p shr 8 and 0xFF
            val b = p and 0xFF
            if (minOf(r, g, b) > 200) {
                minX = minOf(minX, x)
                maxX = maxOf(maxX, x)
            }
        }
        return when (maxX - minX) {
            in 128..200 -> SpotifyUser.Shampoe
            in 60..127 -> SpotifyUser.Isabel
            else -> null
        }
    }
}
