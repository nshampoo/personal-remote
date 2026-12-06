package com.shampoe.remote.core

object Places {
    const val SUBWAY_FEED = "https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/nyct%2Fgtfs"
    const val SUBWAY_STOP = "123S"
    const val SUBWAY_LABEL = "72 St downtown"
    const val SUBWAY_ALERTS = "https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/camsys%2Fsubway-alerts.json"
    const val SUBWAY_STATION = "123"
    val SUBWAY_ROUTES = setOf("1", "2", "3")

    // Reserve this IP for the TV on the router so it never changes.
    const val TV_HOST = "192.168.1.189"
    const val TV_PORT = 5555
    // The Fire TV remote's input device. Keys are sent to it; see TvCommands.
    const val TV_REMOTE_NAME = "Amazon Fire TV Remote"
    const val TV_INPUT_FALLBACK = "/dev/input/event4"
    const val SPOTIFY_PACKAGE = "com.spotify.tv.android"
    val TV_APPS = listOf(
        TvApp("Spotify", "$SPOTIFY_PACKAGE/.SpotifyTVActivity"),
        TvApp("Netflix", "com.netflix.ninja/.MainActivity"),
        TvApp("YouTube", "com.amazon.firetv.youtube/dev.cobalt.app.MainActivity"),
        TvApp("YouTube TV", "com.amazon.firetv.youtube.tv/dev.cobalt.app.MainActivity"),
        TvApp("Prime Video", "com.amazon.firebat/com.amazon.pyrocore.IgnitionActivity"),
        TvApp("Hulu", "com.hulu.plus/.SplashActivity"),
    )

    const val BIKE_STATUS = "https://gbfs.citibikenyc.com/gbfs/en/station_status.json"
    val BIKE_STATIONS = listOf(
        BikeStation("66dd4d70-0aca-11e7-82f6-3863bb44ef7c", "Riverside & 72"),
        BikeStation("66dd52c8-0aca-11e7-82f6-3863bb44ef7c", "Amsterdam & 70"),
    )
}
