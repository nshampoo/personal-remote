package com.shampoe.remote

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Arrival
import com.shampoe.remote.core.Dock
import com.shampoe.remote.core.Places
import com.shampoe.remote.core.minutesAway
import com.shampoe.remote.core.upcomingOn
import kotlin.math.roundToInt

// A schematic of the blocks around home, drawn on the Manhattan street grid (avenues straight up).
// Points are meters: `across` grows east from Amsterdam Ave, `along` grows north from W 72 St.
// Bike and subway spots come from their real coordinates; home is estimated from the address.
private data class GridPoint(val across: Float, val along: Float)

private const val BLOCK = 90f
private fun street(n: Int) = (n - 72) * BLOCK
private const val WEST_END = -285f
private const val AMSTERDAM = 5f
private const val COLUMBUS = 300f
private val HOME = GridPoint(-165f, street(71) + 14f)
private val STATION = GridPoint(5f, -3f)
private val BIKE_SPOTS = listOf(GridPoint(-378f, 53f), GridPoint(-11f, -135f))
private const val WEST = -440f
private const val EAST = 150f

private val StreetColor = Color(0xFF2E2950)
private val AvenueColor = Color(0xFF3A3463)
private val ParkColor = Color(0xFF173A30)
private val RiverColor = Color(0xFF16204A)

@Composable
fun MapTile(
    arrivals: List<Arrival>?, docks: List<Dock>?, alertCount: Int, nowSeconds: Long,
    onAlerts: () -> Unit, onSubway: () -> Unit, onBikes: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(390.dp).clip(RoundedCornerShape(28.dp)).background(Surface)) {
        val scale = maxWidth / (EAST - WEST)
        val north = -40f + (maxHeight / scale) / 2
        fun x(p: GridPoint): Dp = scale * (p.across - WEST)
        fun y(p: GridPoint): Dp = scale * (north - p.along)
        val text = rememberTextMeasurer()

        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / (EAST - WEST)
            fun o(across: Float, along: Float) = Offset((across - WEST) * s, (north - along) * s)
            fun poly(vararg p: Pair<Float, Float>) = Path().apply {
                moveTo(o(p[0].first, p[0].second).x, o(p[0].first, p[0].second).y)
                for (q in p.drop(1)) lineTo(o(q.first, q.second).x, o(q.first, q.second).y)
            }
            // Hudson and Riverside Park west of Riverside Dr, from 72nd up.
            drawPath(poly(-1000f to 0f, -330f to 0f, -420f to 600f, -1000f to 600f).apply { close() }, ParkColor)
            drawPath(poly(-1000f to -50f, -560f to 0f, -620f to 600f, -1000f to 600f).apply { close() }, RiverColor)

            val label = TextStyle(color = Muted.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            for (n in 68..76) {
                val west = if (n >= 72) -330f - (n - 72) * 22f else WEST_END - 40f
                drawLine(StreetColor, o(west, street(n)), o(COLUMBUS, street(n)), 3.dp.toPx(), StrokeCap.Round)
                if (n !in 70..74) continue
                val t = text.measure("$n St", label)
                drawText(t, topLeft = Offset(size.width - t.size.width - 10.dp.toPx(), o(0f, street(n)).y - t.size.height - 1.dp.toPx()))
            }
            for (a in listOf(WEST_END, AMSTERDAM, COLUMBUS)) {
                drawLine(AvenueColor, o(a, -900f), o(a, 900f), 6.dp.toPx())
            }
            drawPath(poly(300f to -630f, 0f to 0f, -60f to 660f), AvenueColor, style = Stroke(7.dp.toPx()))
            drawPath(poly(-330f to 0f, -420f to 600f), AvenueColor, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            drawText(text, "West End", o(WEST_END + 10f, street(69) - 10f), label)
            drawText(text, "Amsterdam", o(AMSTERDAM + 12f, street(74) + 50f), label)
            drawText(text, "Broadway", o(-150f, street(74) + 50f), label)
            drawText(text, "Riverside", o(WEST + 10f, street(74) + 50f), label)
        }

        Pin(x(HOME), y(HOME), 0.5f, 0.5f) {
            Box(
                Modifier.size(38.dp).border(3.dp, Color.White, CircleShape).padding(3.dp).background(Accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) { GlyphIcon(Glyph.Home, Ink, 18.dp) }
        }

        Dot(x(STATION), y(STATION), MtaRed)
        Pin(x(STATION), y(STATION) - 12.dp, 0.5f, 1f) {
            Column(
                Modifier.press(RoundedCornerShape(16.dp), onClick = onSubway).background(gradient(SubwayColors)).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (routes in listOf(Places.SUBWAY_LOCAL, Places.SUBWAY_EXPRESS)) {
                    val next = arrivals?.let { upcomingOn(it, routes, nowSeconds, limit = 1).firstOrNull() }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RouteBullet(next?.route ?: routes.first(), 24)
                        val m = next?.let { minutesAway(it, nowSeconds) }
                        Text(
                            when {
                                m == null -> "--"
                                m <= 0 -> "Now"
                                else -> "$m min"
                            },
                            color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, softWrap = false,
                        )
                    }
                }
            }
        }

        for ((i, spot) in BIKE_SPOTS.withIndex()) {
            val dock = docks?.getOrNull(i)
            val below = spot.along < 0
            Dot(x(spot), y(spot), BikeColors[0])
            Pin(x(spot), y(spot) + if (below) 12.dp else (-12).dp, 0.5f, if (below) 0f else 1f) {
                Column(Modifier.press(RoundedCornerShape(16.dp), onClick = onBikes).background(gradient(BikeColors)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(Glyph.Bolt, Ink, 18.dp)
                        Text(
                            if (dock == null) "--" else if (!dock.open) "Closed" else "${dock.ebikes}",
                            color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    if (dock != null && dock.open) {
                        Text("${dock.classic} bikes · ${dock.openDocks} docks", color = TileMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, softWrap = false)
                    }
                }
            }
        }

        if (alertCount > 0) {
            Chip(Modifier.align(Alignment.BottomEnd).padding(14.dp).press(CircleShape, onClick = onAlerts).background(PowerRed.copy(alpha = 0.85f))) {
                GlyphIcon(Glyph.Alert, Ink, 16.dp)
                Text(if (alertCount == 1) "1 alert" else "$alertCount alerts", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// Places content so the point (ax, ay) of it, as fractions of its size, sits at (x, y).
@Composable
private fun Pin(x: Dp, y: Dp, ax: Float, ay: Float, content: @Composable () -> Unit) {
    Box(
        Modifier.layout { m, c ->
            val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
            // Kept inside the map so a spot near the edge still shows its whole card.
            val edge = 8.dp.roundToPx()
            val left = (x.toPx() - p.width * ax).roundToInt().coerceIn(edge, maxOf(edge, c.maxWidth - p.width - edge))
            layout(0, 0) { p.place(left, (y.toPx() - p.height * ay).roundToInt()) }
        },
    ) { content() }
}

@Composable
private fun Dot(x: Dp, y: Dp, color: Color) = Pin(x, y, 0.5f, 0.5f) {
    Box(Modifier.size(16.dp).border(3.dp, Color.White, CircleShape).padding(3.dp).background(color, CircleShape))
}
