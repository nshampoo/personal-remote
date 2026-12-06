package com.shampoe.remote.core

// Minimal protobuf wire-format reader: just enough to walk GTFS-realtime messages.
class ProtoReader(private val buf: ByteArray, private var pos: Int = 0, private val end: Int = buf.size) {
    fun hasMore() = pos < end

    fun readVarint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val b = buf[pos++].toInt()
            result = result or ((b and 0x7f).toLong() shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
    }

    fun readMessage(): ProtoReader {
        val len = readVarint().toInt()
        val sub = ProtoReader(buf, pos, pos + len)
        pos += len
        return sub
    }

    fun readString(): String {
        val len = readVarint().toInt()
        val s = String(buf, pos, len, Charsets.UTF_8)
        pos += len
        return s
    }

    fun skip(wireType: Int) {
        when (wireType) {
            0 -> readVarint()
            1 -> pos += 8
            2 -> {
                // Read len first: `pos += readVarint()` would add to the pos from before the varint.
                val len = readVarint().toInt()
                pos += len
            }
            5 -> pos += 4
            else -> error("Unsupported wire type $wireType")
        }
    }

    // Calls block(fieldNumber, wireType) for each field; block must consume or skip the value.
    inline fun forEachField(block: ProtoReader.(field: Int, wireType: Int) -> Unit) {
        while (hasMore()) {
            val tag = readVarint().toInt()
            block(this, tag ushr 3, tag and 7)
        }
    }
}
