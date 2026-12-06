package com.shampoe.remote.core

data class Arrival(val route: String, val epochSeconds: Long)

// Field numbers from gtfs-realtime.proto.
// FeedMessage.entity=2, FeedEntity.trip_update=3, TripUpdate.trip=1, TripUpdate.stop_time_update=2,
// TripDescriptor.route_id=5, StopTimeUpdate.arrival=2, .departure=3, .stop_id=4, StopTimeEvent.time=2.
fun arrivalsAt(feed: ByteArray, stopId: String): List<Arrival> {
    val result = mutableListOf<Arrival>()
    ProtoReader(feed).forEachField { field, wire ->
        if (field == 2 && wire == 2) {
            readEntity(readMessage(), stopId)?.let(result::add)
        } else skip(wire)
    }
    return result
}

private fun readEntity(entity: ProtoReader, stopId: String): Arrival? {
    var arrival: Arrival? = null
    entity.forEachField { field, wire ->
        if (field == 3 && wire == 2) arrival = readTripUpdate(readMessage(), stopId) else skip(wire)
    }
    return arrival
}

private fun readTripUpdate(trip: ProtoReader, stopId: String): Arrival? {
    var route = ""
    var time: Long? = null
    trip.forEachField { field, wire ->
        when {
            field == 1 && wire == 2 -> route = readRoute(readMessage())
            field == 2 && wire == 2 -> readStopTime(readMessage(), stopId)?.let { time = it }
            else -> skip(wire)
        }
    }
    return time?.let { Arrival(route, it) }
}

private fun readRoute(descriptor: ProtoReader): String {
    var route = ""
    descriptor.forEachField { field, wire ->
        if (field == 5 && wire == 2) route = readString() else skip(wire)
    }
    return route
}

private fun readStopTime(update: ProtoReader, stopId: String): Long? {
    var id = ""
    var arrival: Long? = null
    var departure: Long? = null
    update.forEachField { field, wire ->
        when {
            field == 2 && wire == 2 -> arrival = readEventTime(readMessage())
            field == 3 && wire == 2 -> departure = readEventTime(readMessage())
            field == 4 && wire == 2 -> id = readString()
            else -> skip(wire)
        }
    }
    return if (id == stopId) arrival ?: departure else null
}

private fun readEventTime(event: ProtoReader): Long? {
    var time: Long? = null
    event.forEachField { field, wire ->
        if (field == 2 && wire == 0) time = readVarint() else skip(wire)
    }
    return time
}

fun upcoming(arrivals: List<Arrival>, nowSeconds: Long, limit: Int = 6): List<Arrival> =
    arrivals.filter { it.epochSeconds >= nowSeconds }.sortedBy { it.epochSeconds }.take(limit)

// Next trains on `routes` only, e.g. the 1 local or the 2/3 express.
fun upcomingOn(arrivals: List<Arrival>, routes: Set<String>, nowSeconds: Long, limit: Int = 3): List<Arrival> =
    upcoming(arrivals.filter { it.route in routes }, nowSeconds, limit)

fun minutesAway(arrival: Arrival, nowSeconds: Long): Long = (arrival.epochSeconds - nowSeconds) / 60
