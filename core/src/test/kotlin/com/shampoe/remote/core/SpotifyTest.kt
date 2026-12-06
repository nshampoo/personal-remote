package com.shampoe.remote.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpotifyTest {
    private fun shot(textFrom: Int, textTo: Int): IntArray {
        val px = IntArray(1920 * 1080) { 0xFF181818.toInt() }
        for (y in 640 until 660) for (x in textFrom..textTo) px[y * 1920 + x] = 0xFFFFFFFF.toInt()
        return px
    }

    @Test
    fun knownUntilStale() {
        assertEquals(SpotifyUser.Isabel, SpotifySwitch.known(SpotifyUser.Isabel, 1000, 1000 + 3599))
        assertNull(SpotifySwitch.known(SpotifyUser.Isabel, 1000, 1000 + 3600))
        assertNull(SpotifySwitch.known(null, 1000, 1000))
    }

    @Test
    fun pickKeys() {
        assertEquals(listOf(TvKey.Select), SpotifySwitch.pickKeys(SpotifyUser.Shampoe, SpotifyUser.Shampoe))
        assertEquals(listOf(TvKey.Right, TvKey.Select), SpotifySwitch.pickKeys(SpotifyUser.Shampoe, SpotifyUser.Isabel))
    }

    @Test
    fun currentUserFromNameWidth() {
        assertEquals(SpotifyUser.Shampoe, SpotifySwitch.currentUser(1920, 1080, shot(688, 847)))
        assertEquals(SpotifyUser.Isabel, SpotifySwitch.currentUser(1920, 1080, shot(720, 815)))
        assertNull(SpotifySwitch.currentUser(1920, 1080, shot(0, -1)))
        assertNull(SpotifySwitch.currentUser(1280, 720, IntArray(1280 * 720)))
    }
}
