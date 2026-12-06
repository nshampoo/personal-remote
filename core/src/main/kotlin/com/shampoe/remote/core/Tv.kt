package com.shampoe.remote.core

enum class TvKey(val keycode: String) {
    VolumeUp("KEYCODE_VOLUME_UP"),
    VolumeDown("KEYCODE_VOLUME_DOWN"),
    Mute("KEYCODE_VOLUME_MUTE"),
    PlayPause("KEYCODE_MEDIA_PLAY_PAUSE"),
    Home("KEYCODE_HOME"),
    Back("KEYCODE_BACK"),
    Menu("KEYCODE_MENU"),
    Rewind("KEYCODE_MEDIA_REWIND"),
    FastForward("KEYCODE_MEDIA_FAST_FORWARD"),
    Up("KEYCODE_DPAD_UP"),
    Down("KEYCODE_DPAD_DOWN"),
    Left("KEYCODE_DPAD_LEFT"),
    Right("KEYCODE_DPAD_RIGHT"),
    Select("KEYCODE_DPAD_CENTER"),
}

data class TvApp(val label: String, val component: String)

object TvCommands {
    const val POWER_STATE = "dumpsys power | grep mWakefulness="

    fun key(key: TvKey) = "input keyevent ${key.keycode}"

    fun launch(app: TvApp) = "am start -n ${app.component}"

    // Fire TV has no reliable power toggle key, so read the state and send the opposite.
    fun powerToggle(powerStateOutput: String): String =
        if (isAwake(powerStateOutput)) "input keyevent KEYCODE_SLEEP" else "input keyevent KEYCODE_WAKEUP"

    fun isAwake(powerStateOutput: String) = powerStateOutput.contains("mWakefulness=Awake")
}
