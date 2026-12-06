package com.shampoe.remote.core

// One capability change for Govee's cloud API. `value` is raw JSON.
data class GoveeCommand(val type: String, val instance: String, val value: String)

data class GoveeColor(val label: String, val rgb: Int, val kelvin: Int? = null)

data class GoveeScene(val label: String, val id: Int, val paramId: Int)

object Govee {
    const val API = "https://openapi.api.govee.com/router/api/v1"
    const val SKU = "H6199"
    const val DEVICE = "CB:8F:C4:36:39:34:48:20"

    // The API can't turn on camera mode (DreamView) for this strip, so "Match TV" recalls a
    // snapshot saved in the Govee app while camera mode was on. ID from the API's device list.
    const val MATCH_TV_SNAPSHOT = 4706331

    // Whites use color temperature; rgb is only for drawing their swatch.
    val COLORS = listOf(
        GoveeColor("Warm", 0xFFD8A6, kelvin = 2700),
        GoveeColor("Cool", 0xEAF2FF, kelvin = 6500),
        GoveeColor("Red", 0xFF0000),
        GoveeColor("Orange", 0xFF6A00),
        GoveeColor("Yellow", 0xFFD000),
        GoveeColor("Green", 0x00FF40),
        GoveeColor("Teal", 0x00E0C0),
        GoveeColor("Blue", 0x0040FF),
        GoveeColor("Purple", 0x8A00FF),
        GoveeColor("Pink", 0xFF2E9A),
    )

    // IDs from the API's device/scenes list for this strip.
    val SCENES = listOf(
        GoveeScene("Movie", 168, 150),
        GoveeScene("Sunset", 129, 111),
        GoveeScene("Aurora", 135, 21052),
        GoveeScene("Fire", 145, 21060),
        GoveeScene("Starry sky", 137, 21056),
        GoveeScene("Deep sea", 148, 130),
        GoveeScene("Candlelight", 153, 135),
        GoveeScene("Rainbow", 144, 126),
        GoveeScene("Christmas", 150, 21076),
    )

    fun power(on: Boolean) = GoveeCommand("devices.capabilities.on_off", "powerSwitch", if (on) "1" else "0")

    fun brightness(percent: Int) =
        GoveeCommand("devices.capabilities.range", "brightness", percent.coerceIn(1, 100).toString())

    fun color(c: GoveeColor) =
        if (c.kelvin != null) GoveeCommand("devices.capabilities.color_setting", "colorTemperatureK", c.kelvin.toString())
        else GoveeCommand("devices.capabilities.color_setting", "colorRgb", c.rgb.toString())

    fun scene(s: GoveeScene) =
        GoveeCommand("devices.capabilities.dynamic_scene", "lightScene", """{"id":${s.id},"paramId":${s.paramId}}""")

    fun snapshot(id: Int) = GoveeCommand("devices.capabilities.dynamic_scene", "snapshot", id.toString())

    private const val TARGET = """"sku":"$SKU","device":"$DEVICE""""

    fun controlBody(c: GoveeCommand, requestId: String) =
        """{"requestId":"$requestId","payload":{$TARGET,"capability":{"type":"${c.type}","instance":"${c.instance}","value":${c.value}}}}"""

    fun stateBody(requestId: String) = """{"requestId":"$requestId","payload":{$TARGET}}"""
}
