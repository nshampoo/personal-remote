package com.shampoe.remote

import com.shampoe.remote.core.Govee
import com.shampoe.remote.core.GoveeCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

// What the strip reported, plus the last scene we set (the API doesn't report scenes back).
data class GoveeState(val on: Boolean? = null, val brightness: Int? = null, val rgb: Int? = null, val kelvin: Int? = null, val scene: String? = null)

class GoveeClient(private val apiKey: String = BuildConfig.GOVEE_API_KEY) {
    val configured get() = apiKey.isNotBlank()

    private fun post(path: String, body: String): JSONObject {
        val conn = URL("${Govee.API}/$path").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        conn.doOutput = true
        conn.setRequestProperty("Govee-API-Key", apiKey)
        conn.setRequestProperty("Content-Type", "application/json")
        conn.outputStream.use { it.write(body.toByteArray()) }
        val stream = if (conn.responseCode < 400) conn.inputStream else conn.errorStream
        val json = JSONObject(stream.use { String(it.readBytes()) })
        if (json.optInt("code") != 200) error(json.optString("msg", "Govee error ${conn.responseCode}"))
        return json
    }

    suspend fun send(command: GoveeCommand) = withContext(Dispatchers.IO) {
        val result = post("device/control", Govee.controlBody(command, UUID.randomUUID().toString()))
        val status = result.optJSONObject("capability")?.optJSONObject("state")?.optString("status")
        if (status != null && status != "success") error(result.optString("msg"))
    }

    suspend fun state(): GoveeState = withContext(Dispatchers.IO) {
        val caps = post("device/state", Govee.stateBody(UUID.randomUUID().toString()))
            .getJSONObject("payload").getJSONArray("capabilities")
        val values = (0 until caps.length()).map { caps.getJSONObject(it) }
            .associate { it.getString("instance") to it.getJSONObject("state").opt("value") }
        fun int(name: String) = (values[name] as? Number)?.toInt()
        GoveeState(
            on = int("powerSwitch")?.let { it == 1 },
            brightness = int("brightness"),
            rgb = int("colorRgb"),
            kelvin = int("colorTemperatureK")?.takeIf { it > 0 },
        )
    }
}
