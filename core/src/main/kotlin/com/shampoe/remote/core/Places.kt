package com.shampoe.remote.core

object Places {
    const val SUBWAY_FEED = "https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/nyct%2Fgtfs"
    const val SUBWAY_STOP = "123S"
    const val SUBWAY_LABEL = "72 St downtown"
    const val SUBWAY_ALERTS = "https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/camsys%2Fsubway-alerts.json"
    const val SUBWAY_STATION = "123"
    val SUBWAY_ROUTES = setOf("1", "2", "3")

    const val BIKE_STATUS = "https://gbfs.citibikenyc.com/gbfs/en/station_status.json"
    val BIKE_STATIONS = listOf(
        BikeStation("66dd4d70-0aca-11e7-82f6-3863bb44ef7c", "Riverside & 72"),
        BikeStation("66dd52c8-0aca-11e7-82f6-3863bb44ef7c", "Amsterdam & 70"),
    )
}
