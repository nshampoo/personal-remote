package com.shampoe.remote.core

import kotlin.test.Test
import kotlin.test.assertEquals

class TvAndWifiTest {
    @Test
    fun powerToggleSendsOpposite() {
        assertEquals("input keyevent KEYCODE_SLEEP", TvCommands.powerToggle("  mWakefulness=Awake\n"))
        assertEquals("input keyevent KEYCODE_WAKEUP", TvCommands.powerToggle("  mWakefulness=Asleep\n"))
        assertEquals("input keyevent KEYCODE_WAKEUP", TvCommands.powerToggle("  mWakefulness=Dozing\n"))
    }

    @Test
    fun keyAndLaunch() {
        assertEquals("input keyevent KEYCODE_VOLUME_UP", TvCommands.key(TvKey.VolumeUp))
        assertEquals("am start -n a.b/.Main", TvCommands.launch(TvApp("A", "a.b/.Main")))
    }

    @Test
    fun wifiPayload() {
        assertEquals("WIFI:T:WPA;S:Home;P:secret;;", wifiQrPayload("Home", "secret"))
        assertEquals("""WIFI:T:WPA;S:My\;Net;P:a\:b\\c\,d\"e;;""", wifiQrPayload("My;Net", """a:b\c,d"e"""))
        assertEquals("WIFI:T:nopass;S:Guest;;", wifiQrPayload("Guest", ""))
    }
}
