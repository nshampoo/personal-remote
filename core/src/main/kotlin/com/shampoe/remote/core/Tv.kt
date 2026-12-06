package com.shampoe.remote.core

// linuxCode is the kernel key code the TV's IR receiver sends for the physical remote button.
enum class TvKey(val linuxCode: Int) {
    Power(116),
    VolumeUp(115),
    VolumeDown(114),
    Mute(113),
    PlayPause(164),
    Home(172),
    Back(158),
    Menu(139),
    Rewind(168),
    FastForward(208),
    Up(103),
    Down(108),
    Left(105),
    Right(106),
    Select(353),
}

data class TvApp(val label: String, val component: String)

object TvCommands {
    // `input keyevent` starts a Java process and takes 2-4 s on the TV. Writing raw events to the
    // IR receiver with `sendevent` acts like a real remote press and takes well under a second.
    fun key(key: TvKey, device: String = Places.TV_INPUT_DEVICE): String {
        val c = key.linuxCode
        return "sendevent $device 1 $c 1; sendevent $device 0 0 0; sendevent $device 1 $c 0; sendevent $device 0 0 0"
    }

    fun launch(app: TvApp) = "am start -n ${app.component}"
}
