package com.shampoe.remote.core

import java.nio.ByteBuffer
import java.nio.ByteOrder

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
    // Each volume press moves the TV 1 step out of 100.
    const val VOLUME_STEP = 5

    // `input keyevent` starts a Java process and takes 2-4 s on the TV, and `sendevent` starts one
    // per event. Instead one `printf` writes the raw input events (down, sync, up, sync) to the
    // remote's input device: about 0.1 s even for several presses. The TV's userspace is 32-bit,
    // so each event is 16 bytes: zero timestamp, type, code, value.
    // The IR receiver device doesn't map Home or OK, so we use the Bluetooth remote's device.
    fun key(key: TvKey, device: String): String {
        val times = if (key == TvKey.VolumeUp || key == TvKey.VolumeDown) VOLUME_STEP else 1
        val press = event(1, key.linuxCode, 1) + event(0, 0, 0) + event(1, key.linuxCode, 0) + event(0, 0, 0)
        val bytes = List(times) { press }.reduce(ByteArray::plus)
        return "printf '${bytes.joinToString("") { "\\%03o".format(it.toInt() and 0xff) }}' > $device"
    }

    private fun event(type: Int, code: Int, value: Int): ByteArray =
        ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0).putInt(0).putShort(type.toShort()).putShort(code.toShort()).putInt(value).array()

    // Event numbers can change across reboots, so find the remote's device by name.
    const val FIND_REMOTE =
        "for d in /dev/input/event*; do getevent -i \$d 2>/dev/null | grep -q '${Places.TV_REMOTE_NAME}' && echo \$d; done; true"

    fun launch(app: TvApp) = "am start -n ${app.component}"
}
