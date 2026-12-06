package com.shampoe.remote.core

// linuxCode is the kernel key code the Fire TV's Bluetooth remote sends (from its keylayout,
// /system/usr/keylayout/Vendor_0171_Product_0414.kl on the TV).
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
    Select(96),
}

data class TvApp(val label: String, val component: String, val favorite: Boolean = false)

object TvCommands {
    // `input keyevent` starts a Java process and takes 2-4 s on the TV. Writing raw events to the
    // remote's input device with `sendevent` acts like a real press and takes well under a second.
    // The IR receiver device doesn't map Home or OK, so we use the Bluetooth remote's device.
    fun key(key: TvKey, device: String): String {
        val c = key.linuxCode
        return "sendevent $device 1 $c 1; sendevent $device 0 0 0; sendevent $device 1 $c 0; sendevent $device 0 0 0"
    }

    // Event numbers can change across reboots, so find the remote's device by name.
    const val FIND_REMOTE =
        "for d in /dev/input/event*; do getevent -i \$d 2>/dev/null | grep -q '${Places.TV_REMOTE_NAME}' && echo \$d; done; true"

    fun launch(app: TvApp) = "am start -n ${app.component}"
}
