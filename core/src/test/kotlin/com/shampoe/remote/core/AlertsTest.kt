package com.shampoe.remote.core

import kotlin.test.Test
import kotlin.test.assertEquals

class AlertsTest {
    private fun alert(
        text: String,
        routes: Set<String> = setOf("1"),
        stops: Set<String> = emptySet(),
        start: Long = 0,
        end: Long? = null,
    ) = Alert("Delays", text, routes, stops, listOf(ActivePeriod(start, end)))

    private fun relevant(vararg alerts: Alert, now: Long = 100) =
        relevantAlerts(alerts.toList(), now, setOf("1", "2", "3"), "123", "downtown", "uptown").map { it.text }

    @Test
    fun keepsRouteWideAndOurStation() {
        assertEquals(
            listOf("[2][3] runs every 12 minutes", "downtown [1] skips 66 St"),
            relevant(
                alert("[2][3] runs every 12 minutes", routes = setOf("2", "3")),
                alert("downtown [1] skips 66 St", stops = setOf("123", "124")),
                alert("In Brooklyn, no [3]", routes = setOf("3"), stops = setOf("250", "251")),
            ),
        )
    }

    @Test
    fun dropsOtherRoutesAndInactive() {
        assertEquals(
            emptyList(),
            relevant(
                alert("[G] delays", routes = setOf("G")),
                alert("later", start = 200),
                alert("over", end = 50),
            ),
        )
    }

    @Test
    fun dropsOtherDirectionOnly() {
        assertEquals(
            listOf("uptown and downtown [1] delays"),
            relevant(
                alert("uptown [1] skips 66 St", stops = setOf("123S")),
                alert("uptown and downtown [1] delays"),
            ),
        )
    }

    @Test
    fun dedupesSameText() {
        assertEquals(1, relevant(alert("same"), alert("same")).size)
    }

    @Test
    fun plainText() {
        assertEquals("2, 3 runs every 12 minutes", plainAlertText("[2][3] runs every 12 minutes"))
        assertEquals("No 3 at Wakefield", plainAlertText("No [3] at Wakefield"))
    }
}
