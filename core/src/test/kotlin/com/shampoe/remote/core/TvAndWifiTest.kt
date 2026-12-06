package com.shampoe.remote.core

import kotlin.test.Test
import kotlin.test.assertEquals

class TvAndWifiTest {
    @Test
    fun keyWritesDownSyncUpSync() {
        val zero = "\\000".repeat(8)
        val sync = zero + "\\000".repeat(8)
        val down = zero + "\\001\\000\\140\\000\\001\\000\\000\\000"
        val up = zero + "\\001\\000\\140\\000\\000\\000\\000\\000"
        assertEquals("printf '$down$sync$up$sync' > /dev/x", TvCommands.key(TvKey.Select, "/dev/x"))
    }

    @Test
    fun volumeKeysPressFiveTimes() {
        val one = TvCommands.key(TvKey.Mute, "/dev/x").removePrefix("printf '").removeSuffix("' > /dev/x")
        val five = TvCommands.key(TvKey.VolumeUp, "/dev/x").removePrefix("printf '").removeSuffix("' > /dev/x")
        assertEquals(5 * one.length, five.length)
        assertEquals(64 * 5 * 4, five.length)
    }

    @Test
    fun launch() {
        assertEquals("am start -n a.b/.Main", TvCommands.launch(TvApp("A", "a.b/.Main")))
    }

    @Test
    fun wifiPayload() {
        assertEquals("WIFI:T:WPA;S:Home;P:secret;;", wifiQrPayload("Home", "secret"))
        assertEquals("""WIFI:T:WPA;S:My\;Net;P:a\:b\\c\,d\"e;;""", wifiQrPayload("My;Net", """a:b\c,d"e"""))
        assertEquals("WIFI:T:nopass;S:Guest;;", wifiQrPayload("Guest", ""))
    }
}
