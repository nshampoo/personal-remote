package com.shampoe.remote.core

object Places {
    const val SUBWAY_FEED = "https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/nyct%2Fgtfs"
    const val SUBWAY_STOP = "123S"
    const val SUBWAY_LABEL = "72 St downtown"
    const val SUBWAY_ALERTS = "https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/camsys%2Fsubway-alerts.json"
    const val SUBWAY_STATION = "123"
    val SUBWAY_ROUTES = setOf("1", "2", "3")
    val SUBWAY_LOCAL = setOf("1")
    val SUBWAY_EXPRESS = setOf("2", "3")

    // Reserve this IP for the TV on the router so it never changes.
    const val TV_HOST = "192.168.1.189"
    const val TV_PORT = 5555
    // The Fire TV remote's input device. Keys are sent to it; see TvCommands.
    const val TV_REMOTE_NAME = "Amazon Fire TV Remote"
    const val TV_INPUT_FALLBACK = "/dev/input/event4"
    const val SPOTIFY_PACKAGE = "com.spotify.tv.android"
    // Every launchable app on the TV (LEANBACK_LAUNCHER activities). Favorites, ordered by how much
    // the TV's usage stats say they're watched, show big; the rest sit under "More".
    val TV_APPS = listOf(
        TvApp("YouTube TV", "com.amazon.firetv.youtube.tv/dev.cobalt.app.MainActivity", favorite = true),
        TvApp("YouTube", "com.amazon.firetv.youtube/dev.cobalt.app.MainActivity", favorite = true),
        TvApp("Spotify", "$SPOTIFY_PACKAGE/.SpotifyTVActivity", favorite = true),
        TvApp("Prime Video", "com.amazon.firebat/com.amazon.pyrocore.IgnitionActivity", favorite = true),
        TvApp("Apple TV", "com.apple.atve.amazon.appletv/.MainActivity", favorite = true),
        TvApp("Max", "com.hbo.hbonow/com.wbd.beam.BeamActivity", favorite = true),
        TvApp("Netflix", "com.netflix.ninja/.MainActivity", favorite = true),
        TvApp("Hulu", "com.hulu.plus/.SplashActivity", favorite = true),
        TvApp("Disney+", "com.disney.disneyplus/com.bamtechmedia.dominguez.main.MainActivity", favorite = true),
        TvApp("Peacock", "com.peacock.peacockfiretv/com.peacock.peacocktv.AmazonMainActivity"),
        TvApp("Paramount+", "com.cbs.ott/com.paramount.android.pplus.features.splash.tv.SplashMediatorActivity"),
        TvApp("Fubo", "com.fubo.firetv.screen/tv.fubo.launcher.DefaultLauncher"),
        TvApp("Fox Sports", "com.foxsports.videogo/com.fox.app.MainActivity"),
        TvApp("NBC Sports", "com.nbcuni.com.nbcsports.liveextra.firetv/com.nbc.nbctvapp.ui.main.view.MainActivity"),
        TvApp("NBA", "com.nbaimd.gametime.nba2011.amazon/com.nba.tv.ui.splash.SplashActivity"),
        TvApp("MLB", "com.bamnetworks.mobile.android.gameday.atbat/mlb.atbat.activity.MainActivity"),
        TvApp("NFL", "com.gotv.nflgamecenter.us.lite/com.nfl.connected.SplashActivity"),
        TvApp("DAZN", "com.dazn/.MainActivity"),
        TvApp("Twitch", "tv.twitch.android.viewer/tv.twitch.starshot64.app.StarshotActivity"),
        TvApp("TikTok", "com.tiktok.tv/com.ss.android.ugc.aweme.tv.feed.MainTvActivity"),
        TvApp("Amazon Music", "com.amazon.bueller.music/com.amazon.music.MainActivity"),
        TvApp("Steam Link", "com.valvesoftware.steamlink/.SteamShellActivity"),
    )

    const val BIKE_STATUS = "https://gbfs.citibikenyc.com/gbfs/en/station_status.json"
    val BIKE_STATIONS = listOf(
        BikeStation("66dd4d70-0aca-11e7-82f6-3863bb44ef7c", "Riverside & 72"),
        BikeStation("66dd52c8-0aca-11e7-82f6-3863bb44ef7c", "Amsterdam & 70"),
    )
}
