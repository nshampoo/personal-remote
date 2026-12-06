package com.shampoe.remote.core

data class BikeStation(val id: String, val name: String)

data class Dock(val name: String, val classic: Int, val ebikes: Int, val openDocks: Int, val open: Boolean)

// GBFS num_bikes_available includes e-bikes, so classic bikes are the difference.
fun dockFrom(station: BikeStation, bikes: Int, ebikes: Int, docks: Int, renting: Boolean) =
    Dock(station.name, classic = maxOf(0, bikes - ebikes), ebikes = ebikes, openDocks = docks, open = renting)
