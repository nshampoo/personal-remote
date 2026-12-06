package com.shampoe.remote.core

import kotlin.test.Test
import kotlin.test.assertEquals

class CitiBikeTest {
    private val station = BikeStation("id", "Riverside & 72")

    @Test
    fun classicExcludesEbikes() {
        assertEquals(Dock("Riverside & 72", classic = 5, ebikes = 1, openDocks = 31, open = true),
            dockFrom(station, bikes = 6, ebikes = 1, docks = 31, renting = true))
    }

    @Test
    fun classicNeverNegative() {
        assertEquals(0, dockFrom(station, bikes = 1, ebikes = 3, docks = 0, renting = false).classic)
    }
}
