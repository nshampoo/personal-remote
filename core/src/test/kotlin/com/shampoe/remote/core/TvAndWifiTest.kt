package com.shampoe.remote.core

import kotlin.test.Test
import kotlin.test.assertEquals

class TvAndWifiTest {
    @Test
    fun keySendsDownAndUpWithSyncs() {
        assertEquals(
            "sendevent /dev/x 1 115 1; sendevent /dev/x 0 0 0; sendevent /dev/x 1 115 0; sendevent /dev/x 0 0 0",
            TvCommands.key(TvKey.VolumeUp, "/dev/x"),
        )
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
