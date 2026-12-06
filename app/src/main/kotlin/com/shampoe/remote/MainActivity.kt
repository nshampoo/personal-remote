package com.shampoe.remote

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.shampoe.remote.core.TvKey
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {
    // The phone's volume buttons go to the TV. One press can wait while another is sending;
    // tryEmit drops any more, so holding a button doesn't pile up presses.
    private val volumeKeys = MutableSharedFlow<TvKey>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val tv = TvController(filesDir)
        setContent { RemoteScreen(tv, volumeKeys, onClockLongPress = { Kiosk.unlock(this) }) }
    }

    override fun onResume() {
        super.onResume()
        Kiosk.lock(this)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP -> true.also { volumeKeys.tryEmit(TvKey.VolumeUp) }
        KeyEvent.KEYCODE_VOLUME_DOWN -> true.also { volumeKeys.tryEmit(TvKey.VolumeDown) }
        else -> super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || super.onKeyUp(keyCode, event)
}
