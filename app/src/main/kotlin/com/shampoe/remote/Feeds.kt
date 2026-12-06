package com.shampoe.remote

import com.shampoe.remote.core.ActivePeriod
import com.shampoe.remote.core.Alert
import com.shampoe.remote.core.Arrival
import com.shampoe.remote.core.Dock
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.arrivalsAt
import com.shampoe.remote.core.dockFrom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL

private fun download(url: String): ByteArray {
    val conn = URL(url).openConnection().apply {
        connectTimeout = 10_000
        readTimeout = 15_000
    }
    return conn.getInputStream().use { it.readBytes() }
}

suspend fun fetchArrivals(): List<Arrival> = withContext(Dispatchers.IO) {
    arrivalsAt(download(Places.SUBWAY_FEED), Places.SUBWAY_STOP)
}

suspend fun fetchDocks(): List<Dock> = withContext(Dispatchers.IO) {
    val stations = JSONObject(String(download(Places.BIKE_STATUS))).getJSONObject("data").getJSONArray("stations")
    val byId = (0 until stations.length()).map { stations.getJSONObject(it) }.associateBy { it.getString("station_id") }
    Places.BIKE_STATIONS.mapNotNull { station ->
        byId[station.id]?.let {
            dockFrom(
                station,
                bikes = it.getInt("num_bikes_available"),
                ebikes = it.optInt("num_ebikes_available"),
                docks = it.getInt("num_docks_available"),
                renting = it.optInt("is_renting", 1) == 1,
            )
        }
    }
}

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

private fun englishText(obj: JSONObject?): String =
    obj?.optJSONArray("translation").objects().firstOrNull { it.optString("language") == "en" }?.optString("text").orEmpty()

suspend fun fetchAlerts(): List<Alert> = withContext(Dispatchers.IO) {
    JSONObject(String(download(Places.SUBWAY_ALERTS))).optJSONArray("entity").objects().mapNotNull { entity ->
        val alert = entity.optJSONObject("alert") ?: return@mapNotNull null
        val informed = alert.optJSONArray("informed_entity").objects()
        Alert(
            type = alert.optJSONObject("transit_realtime.mercury_alert")?.optString("alert_type").orEmpty(),
            text = englishText(alert.optJSONObject("header_text")),
            routes = informed.mapNotNull { it.optString("route_id").ifEmpty { null } }.toSet(),
            stops = informed.mapNotNull { it.optString("stop_id").ifEmpty { null } }.toSet(),
            periods = alert.optJSONArray("active_period").objects().map {
                ActivePeriod(it.optLong("start"), if (it.has("end")) it.getLong("end") else null)
            },
        )
    }
}
