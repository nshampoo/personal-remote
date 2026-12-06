package com.shampoe.remote.core

import kotlin.test.Test
import kotlin.test.assertEquals

class GoveeTest {
    @Test
    fun controlBody() {
        assertEquals(
            """{"requestId":"r","payload":{"sku":"H6199","device":"CB:8F:C4:36:39:34:48:20","capability":{"type":"devices.capabilities.on_off","instance":"powerSwitch","value":1}}}""",
            Govee.controlBody(Govee.power(true), "r"),
        )
    }

    @Test
    fun whitesUseTemperatureAndColorsUseRgb() {
        assertEquals(GoveeCommand("devices.capabilities.color_setting", "colorTemperatureK", "2700"), Govee.color(Govee.COLORS[0]))
        assertEquals(GoveeCommand("devices.capabilities.color_setting", "colorRgb", "16711680"), Govee.color(Govee.COLORS[2]))
    }

    @Test
    fun sceneAndBrightness() {
        assertEquals("""{"id":168,"paramId":150}""", Govee.scene(Govee.SCENES[0]).value)
        assertEquals("100", Govee.brightness(140).value)
        assertEquals(GoveeCommand("devices.capabilities.dynamic_scene", "snapshot", "4706331"), Govee.snapshot(Govee.MATCH_TV_SNAPSHOT))
    }
}
