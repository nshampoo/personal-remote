package com.shampoe.remote

import com.shampoe.remote.core.Places
import com.shampoe.remote.core.TvCommands
import com.shampoe.remote.core.TvKey
import dadb.AdbKeyPair
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// Talks to the TV over the ADB protocol. The first connection shows an "Allow debugging?"
// prompt on the TV; after "always allow" the key stored in keyDir is trusted.
class TvController(private val keyDir: File) {
    private val serial = Dispatchers.IO.limitedParallelism(1)
    private var connection: Dadb? = null
    private var remoteDevice: String? = null

    private fun keyPair(): AdbKeyPair {
        val private = File(keyDir, "adbkey")
        val public = File(keyDir, "adbkey.pub")
        if (!private.exists()) AdbKeyPair.generate(private, public)
        return AdbKeyPair.read(private, public)
    }

    private fun connect(): Dadb = connection
        ?: Dadb.create(Places.TV_HOST, Places.TV_PORT, keyPair(), connectTimeout = 5_000, socketTimeout = 10_000)
            .also { connection = it }

    private suspend fun <T> withTv(block: (Dadb) -> T): T = withContext(serial) {
        try {
            block(connect())
        } catch (e: Exception) {
            // Connections go stale when the TV sleeps or the Wi-Fi blips: reconnect once.
            runCatching { connection?.close() }
            connection = null
            block(connect())
        }
    }

    suspend fun run(command: String): String = withTv { it.shell(command).output }

    // Saves a PNG of what the TV is showing to `into`.
    suspend fun screenshot(into: File) = withTv {
        it.shell("screencap -p /sdcard/remote-shot.png")
        it.pull(into, "/sdcard/remote-shot.png")
    }

    suspend fun key(key: TvKey) {
        val device = remoteDevice
            ?: run(TvCommands.FIND_REMOTE).trim().lines().firstOrNull { it.isNotBlank() }
                .let { it ?: Places.TV_INPUT_FALLBACK }.also { remoteDevice = it }
        run(TvCommands.key(key, device))
    }
}
