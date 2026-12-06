package com.shampoe.remote.core

data class ActivePeriod(val start: Long, val end: Long?)

data class Alert(
    val type: String,
    val text: String,
    val routes: Set<String>,
    val stops: Set<String>,
    val periods: List<ActivePeriod>,
)

// Keeps alerts that touch our routes, are active now, and either name no stops (route-wide)
// or include our station. Drops ones that only mention the other direction.
fun relevantAlerts(
    alerts: List<Alert>,
    nowSeconds: Long,
    routes: Set<String>,
    station: String,
    direction: String,
    otherDirection: String,
): List<Alert> = alerts
    .filter { it.routes.any(routes::contains) }
    .filter { a -> a.periods.any { it.start <= nowSeconds && (it.end == null || nowSeconds <= it.end) } }
    .filter { it.stops.isEmpty() || it.stops.any { s -> s.startsWith(station) } }
    .filter {
        val t = it.text.lowercase()
        !(t.contains(otherDirection) && !t.contains(direction))
    }
    .distinctBy { it.text }

// "[2][3] runs every 12 minutes" -> "2, 3 runs every 12 minutes"
fun plainAlertText(text: String): String =
    text.replace("][", ", ").replace("[", "").replace("]", "").trim()
