package com.shampoe.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Alert
import com.shampoe.remote.core.Arrival
import com.shampoe.remote.core.Dock
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.minutesAway
import com.shampoe.remote.core.plainAlertText
import com.shampoe.remote.core.relevantAlerts
import com.shampoe.remote.core.upcoming
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Background = Color(0xFF0E0E10)
private val Card = Color(0xFF1C1C20)
private val Dim = Color(0xFF9A9AA2)
private val Red123 = Color(0xFFEE352E)
private val AlertBg = Color(0xFF3A2E12)
private val AlertText = Color(0xFFFFD27A)
private const val OFFLINE = "Can't reach the internet"

@Composable
fun RemoteScreen() {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var arrivals by remember { mutableStateOf<List<Arrival>?>(null) }
    var docks by remember { mutableStateOf<List<Dock>?>(null) }
    var alerts by remember { mutableStateOf<List<Alert>>(emptyList()) }
    var subwayFailed by remember { mutableStateOf(false) }
    var bikesFailed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { fetchArrivals() }.onSuccess { arrivals = it }.also { subwayFailed = it.isFailure }
            delay(30_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { fetchAlerts() }.onSuccess { alerts = it }
            delay(120_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { fetchDocks() }.onSuccess { docks = it }.also { bikesFailed = it.isFailure }
            delay(60_000)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Background).padding(horizontal = 24.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Clock(nowMillis)
        Subway(arrivals, alerts, nowMillis / 1000, subwayFailed)
        Bikes(docks, bikesFailed)
    }
}

@Composable
private fun Clock(nowMillis: Long) {
    val date = Date(nowMillis)
    Column {
        Text(SimpleDateFormat("h:mm", Locale.US).format(date), color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Light)
        Text(SimpleDateFormat("EEEE, MMMM d", Locale.US).format(date), color = Dim, fontSize = 20.sp)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Dim, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun Subway(arrivals: List<Arrival>?, alerts: List<Alert>, nowSeconds: Long, failed: Boolean) {
    Column {
        SectionTitle(Places.SUBWAY_LABEL)
        val next = arrivals?.let { upcoming(it, nowSeconds) }
        Column(
            Modifier.fillMaxWidth().background(Card, RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when {
                next == null -> Text(if (failed) OFFLINE else "Loading", color = Dim, fontSize = 22.sp)
                next.isEmpty() -> Text("No trains right now", color = Dim, fontSize = 22.sp)
                else -> next.forEach { ArrivalRow(it, minutesAway(it, nowSeconds)) }
            }
        }
        val ours = relevantAlerts(alerts, nowSeconds, Places.SUBWAY_ROUTES, Places.SUBWAY_STATION, "downtown", "uptown")
        ours.forEach { AlertCard(it) }
    }
}

@Composable
private fun AlertCard(alert: Alert) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(AlertBg, RoundedCornerShape(16.dp)).padding(16.dp)) {
        if (alert.type.isNotEmpty()) Text(alert.type, color = AlertText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(plainAlertText(alert.text), color = Color.White, fontSize = 18.sp)
    }
}

@Composable
private fun ArrivalRow(arrival: Arrival, minutes: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(Red123, CircleShape), contentAlignment = Alignment.Center) {
            Text(arrival.route, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(16.dp))
        Text(if (minutes == 0L) "Now" else "$minutes min", color = Color.White, fontSize = 28.sp)
    }
}

@Composable
private fun Bikes(docks: List<Dock>?, failed: Boolean) {
    Column {
        SectionTitle("Citi Bike")
        if (docks == null) {
            Text(if (failed) OFFLINE else "Loading", color = Dim, fontSize = 22.sp)
            return
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            docks.forEach { DockCard(it, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DockCard(dock: Dock, modifier: Modifier) {
    Column(modifier.background(Card, RoundedCornerShape(20.dp)).padding(18.dp)) {
        Text(dock.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.size(10.dp))
        if (!dock.open) {
            Text("Closed", color = Dim, fontSize = 20.sp)
            return@Column
        }
        Count(dock.classic, "bikes")
        Count(dock.ebikes, "e-bikes")
        Count(dock.openDocks, "docks")
    }
}

@Composable
private fun Count(n: Int, label: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text("$n", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(8.dp))
        Text(label, color = Dim, fontSize = 16.sp, modifier = Modifier.padding(bottom = 5.dp))
    }
}
