package com.shampoe.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Govee
import com.shampoe.remote.core.GoveeColor
import com.shampoe.remote.core.GoveeCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun GoveePanel(client: GoveeClient, onClose: () -> Unit) {
    var state by remember { mutableStateOf(GoveeState()) }
    var sending by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>("Checking the lights...") }
    val scope = rememberCoroutineScope()
    // Where the slider is, in 10% steps. Sent one at a time; steps passed while a send is in
    // flight are skipped, and the last one always lands.
    val brightnessTarget = remember { MutableStateFlow<Int?>(null) }
    LaunchedEffect(Unit) {
        brightnessTarget.filterNotNull().collect { b ->
            sending++
            runCatching { client.send(Govee.brightness(b)) }
                .onSuccess { message = null }
                .onFailure { message = "Govee didn't take that: ${it.message}" }
            sending--
        }
    }

    LaunchedEffect(Unit) {
        runCatching { client.state() }
            .onSuccess { state = it; message = null }
            .onFailure { message = "Couldn't reach Govee: ${it.message}" }
    }

    // Lights up the new choice right away and rolls back if Govee refuses it.
    fun send(command: GoveeCommand, after: GoveeState) {
        val before = state
        state = after
        sending++
        scope.launch {
            runCatching { client.send(command) }
                .onSuccess { message = null }
                .onFailure { state = before; message = "Govee didn't take that: ${it.message}" }
            sending--
        }
    }

    Column(
        Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Done", color = Dim, fontSize = 18.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClose).padding(12.dp))
            Spacer(Modifier.weight(1f))
            Text(if (sending > 0) "Sending..." else "", color = Dim, fontSize = 15.sp, modifier = Modifier.padding(12.dp))
        }
        Text("TV backlight", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)

        Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Card).padding(4.dp)) {
            for (on in listOf(false, true)) {
                Choice(if (on) "On" else "Off", state.on == on, Modifier.weight(1f)) {
                    send(Govee.power(on), state.copy(on = on))
                }
            }
        }

        Choice("Match TV", state.scene == MATCH_TV, Modifier.fillMaxWidth().background(Card, RoundedCornerShape(12.dp))) {
            send(Govee.snapshot(Govee.MATCH_TV_SNAPSHOT), state.copy(on = true, scene = MATCH_TV, rgb = null, kelvin = null))
        }

        Label("Brightness ${state.brightness?.let { "$it%" } ?: ""}")
        Slider(
            value = (state.brightness ?: 50).toFloat(),
            onValueChange = { v ->
                val b = v.roundToInt()
                state = state.copy(brightness = b)
                brightnessTarget.value = b
            },
            valueRange = 10f..100f,
            steps = 8,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Card),
        )

        Label("Color")
        for (row in Govee.COLORS.chunked(5)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (c in row) {
                    Swatch(c, isLit(state, c)) {
                        send(Govee.color(c), state.copy(on = true, rgb = if (c.kelvin == null) c.rgb else null, kelvin = c.kelvin, scene = null))
                    }
                }
            }
        }

        Label("Scenes")
        for (row in Govee.SCENES.chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in row) {
                    Choice(s.label, state.scene == s.label, Modifier.weight(1f).background(Card, RoundedCornerShape(12.dp))) {
                        send(Govee.scene(s), state.copy(on = true, scene = s.label, rgb = null, kelvin = null))
                    }
                }
            }
        }

        message?.let { Text(it, color = AlertText, fontSize = 15.sp) }
    }
}

private const val MATCH_TV = "Match TV"

private fun isLit(state: GoveeState, c: GoveeColor) =
    state.scene == null && if (c.kelvin != null) state.kelvin == c.kelvin else state.kelvin == null && state.rgb == c.rgb

@Composable
private fun Label(text: String) = Text(text, color = Dim, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))

@Composable
private fun Choice(label: String, lit: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).background(if (lit) Color.White else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (lit) Color.Black else Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun Swatch(c: GoveeColor, lit: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Box(
            Modifier.size(52.dp).border(3.dp, if (lit) Color.White else Color.Transparent, CircleShape).padding(5.dp)
                .clip(CircleShape).background(Color(0xFF000000.toInt() or c.rgb)),
        )
        Text(c.label, color = if (lit) Color.White else Dim, fontSize = 12.sp)
    }
}
