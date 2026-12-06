package com.shampoe.remote.core

import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals

// Tiny protobuf writer for building test feeds.
private class Proto {
    val out = ByteArrayOutputStream()
    fun varint(v: Long) {
        var x = v
        while (x and 0x7fL.inv() != 0L) {
            out.write(((x and 0x7f) or 0x80).toInt())
            x = x ushr 7
        }
        out.write(x.toInt())
    }
    fun tag(field: Int, wire: Int) = varint(((field shl 3) or wire).toLong())
    fun int(field: Int, v: Long) = apply { tag(field, 0); varint(v) }
    fun bytes(field: Int, b: ByteArray) = apply { tag(field, 2); varint(b.size.toLong()); out.write(b) }
    fun str(field: Int, s: String) = bytes(field, s.toByteArray())
    fun msg(field: Int, m: Proto) = bytes(field, m.out.toByteArray())
    fun fixed32(field: Int) = apply { tag(field, 5); out.write(ByteArray(4)) }
    fun build() = out.toByteArray()
}

private fun stopTime(stopId: String, arrival: Long? = null, departure: Long? = null) = Proto().apply {
    arrival?.let { msg(2, Proto().int(2, it)) }
    departure?.let { msg(3, Proto().int(2, it)) }
    str(4, stopId)
}

private fun entity(route: String, vararg stops: Proto) = Proto().apply {
    str(1, "id")
    msg(3, Proto().apply {
        msg(1, Proto().str(1, "trip").str(5, route))
        stops.forEach { msg(2, it) }
    })
}

class SubwayTest {
    @Test
    fun findsArrivalsAtStop() {
        val feed = Proto()
            .msg(1, Proto().str(1, "2.0").int(3, 1000))
            .msg(2, entity("1", stopTime("122S", 900), stopTime("123S", 1000)))
            .msg(2, entity("2", stopTime("123N", 1100)))
            .msg(2, entity("3", stopTime("123S", departure = 1200)))
            .build()

        assertEquals(listOf(Arrival("1", 1000), Arrival("3", 1200)), arrivalsAt(feed, "123S"))
    }

    @Test
    fun skipsUnknownFieldsAndRouteAfterStops() {
        val tripUpdate = Proto()
            .msg(2, stopTime("123S", 500))
            .fixed32(99)
            .msg(1, Proto().str(5, "2"))
        val feed = Proto().msg(2, Proto().msg(3, tripUpdate).int(2, 0)).build()

        assertEquals(listOf(Arrival("2", 500)), arrivalsAt(feed, "123S"))
    }

    @Test
    fun largeTimestamps() {
        val feed = Proto().msg(2, entity("1", stopTime("123S", 1_796_580_509))).build()
        assertEquals(1_796_580_509, arrivalsAt(feed, "123S").single().epochSeconds)
    }

    @Test
    fun upcomingDropsPastAndSorts() {
        val list = listOf(Arrival("1", 300), Arrival("2", 100), Arrival("3", 200), Arrival("1", 50))
        assertEquals(listOf("2", "3", "1"), upcoming(list, nowSeconds = 100).map { it.route })
        assertEquals(1, upcoming(list, nowSeconds = 100, limit = 1).size)
    }

    @Test
    fun minutesRoundsDown() {
        assertEquals(2, minutesAway(Arrival("1", 1179), nowSeconds = 1000))
        assertEquals(0, minutesAway(Arrival("1", 1030), nowSeconds = 1000))
    }

    @Test
    fun upcomingOnKeepsOnlyThoseRoutes() {
        val list = listOf(Arrival("2", 200), Arrival("1", 150), Arrival("3", 300), Arrival("1", 50), Arrival("1", 400))
        assertEquals(listOf(150L, 400L), upcomingOn(list, setOf("1"), nowSeconds = 100).map { it.epochSeconds })
        assertEquals(listOf("2", "3"), upcomingOn(list, setOf("2", "3"), nowSeconds = 100).map { it.route })
        assertEquals(1, upcomingOn(list, setOf("2", "3"), nowSeconds = 100, limit = 1).size)
    }
}
