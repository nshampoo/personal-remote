package com.shampoe.remote

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shampoe.remote.core.Govee
import com.shampoe.remote.core.GoveeColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.shampoe.remote.core.GoveeCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val MATCH_TV = "Match TV"

@Composable
fun ColumnScope.LightsSheet(client: GoveeClient) {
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
                .onFailure { message = "Govee didn't take that" }
            sending--
        }
    }
    LaunchedEffect(Unit) {
        runCatching { client.state() }
            .onSuccess { state = it; message = null }
            .onFailure { message = "Can't reach Govee" }
    }

    // Lights up the new choice right away and rolls back if Govee refuses it.
    fun send(command: GoveeCommand, after: GoveeState) {
        val before = state
        state = after
        sending++
        scope.launch {
            runCatching { client.send(command) }
                .onSuccess { message = null }
                .onFailure { state = before; message = "Govee didn't take that" }
            sending--
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(48.dp).background(gradient(LightsColors), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            GlyphIcon(Glyph.Bulb, Ink)
        }
        Column(Modifier.weight(1f)) {
            Text("TV lights", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(if (sending > 0) "Sending..." else message ?: "Behind the TV", color = if (message != null && sending == 0) Warning else Muted, fontSize = 14.sp)
        }
        Toggle(state.on == true) { on -> send(Govee.power(on), state.copy(on = on)) }
    }

    TvGlow(glowOf(state))

    Row(
        Modifier.fillMaxWidth().height(60.dp).press(RoundedCornerShape(22.dp)) {
            send(Govee.snapshot(Govee.MATCH_TV_SNAPSHOT), state.copy(on = true, scene = MATCH_TV, rgb = null, kelvin = null))
        }.background(if (state.scene == MATCH_TV) gradient(TvColors) else solid(Surface)).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GlyphIcon(Glyph.Tv, Ink)
        Text("Match TV", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text("Colors follow the picture", color = if (state.scene == MATCH_TV) TileMuted else Muted, fontSize = 14.sp)
    }

    for (row in Govee.COLORS.chunked(5)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            for (c in row) {
                Swatch(c, isLit(state, c), Modifier.weight(1f)) {
                    send(Govee.color(c), state.copy(on = true, rgb = if (c.kelvin == null) c.rgb else null, kelvin = c.kelvin, scene = null))
                }
            }
        }
    }

    Brightness(state.brightness ?: 50) { b ->
        if (b != state.brightness) {
            state = state.copy(brightness = b)
            brightnessTarget.value = b
        }
    }

    for (row in Govee.SCENES.chunked(3)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (s in row) {
                val lit = state.scene == s.label
                Box(
                    Modifier.weight(1f).height(56.dp).press(RoundedCornerShape(20.dp)) {
                        send(Govee.scene(s), state.copy(on = true, scene = s.label, rgb = null, kelvin = null))
                    }.background(if (lit) gradient(LightsColors) else solid(Surface)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(s.label, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

private fun swatchColor(c: GoveeColor) = Color(0xFF000000.toInt() or c.rgb)

private fun glowOf(state: GoveeState): Color? = when {
    state.on == false -> null
    state.scene != null -> Accent
    state.kelvin != null -> Govee.COLORS.firstOrNull { it.kelvin == state.kelvin }?.let(::swatchColor) ?: Color(0xFFFFD8A6)
    state.rgb != null -> Color(0xFF000000.toInt() or state.rgb)
    else -> null
}

private fun isLit(state: GoveeState, c: GoveeColor) =
    state.scene == null && if (c.kelvin != null) state.kelvin == c.kelvin else state.kelvin == null && state.rgb == c.rgb

// A little TV glowing in the strip's color.
@Composable
private fun TvGlow(color: Color?) {
    val glow by animateColorAsState(color ?: Color.Transparent, label = "glow")
    Box(
        Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(24.dp)).background(Surface).drawBehind {
            drawCircle(
                Brush.radialGradient(listOf(glow.copy(alpha = glow.alpha * 0.9f), Color.Transparent), center, size.width * 0.32f),
                size.width * 0.32f,
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(150.dp, 84.dp).background(Color(0xFF0B0B10), RoundedCornerShape(8.dp)).border(3.dp, Color(0xFF24242C), RoundedCornerShape(8.dp)))
    }
}

@Composable
private fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val knob by animateDpAsState(if (on) 32.dp else 4.dp, label = "knob")
    val track by animateColorAsState(if (on) Accent else Surface2, label = "track")
    // 56 dp tall to tap, like every other control; the track inside is 36 dp.
    Box(
        Modifier.size(72.dp, 56.dp)
            .press(CircleShape, "TV lights", Role.Switch) { onChange(!on) }
            .semantics { toggleableState = ToggleableState(on) },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(64.dp, 36.dp).background(track, CircleShape)) {
            Box(Modifier.offset(x = knob, y = 4.dp).size(28.dp).background(Color.White, CircleShape))
        }
    }
}

@Composable
private fun Swatch(c: GoveeColor, lit: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = swatchColor(c)
    Box(
        modifier.aspectRatio(1f).border(3.dp, if (lit) color else Color.Transparent, CircleShape).padding(6.dp)
            .press(CircleShape, c.label, onClick = onClick).semantics { selected = lit }.background(color),
    )
}

// A pill that fills with the lights color. Drag or tap; snaps to 10% steps.
@Composable
private fun Brightness(value: Int, onChange: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(56.dp).background(Surface, CircleShape)) {
        val width = constraints.maxWidth.toFloat()
        fun pick(x: Float) = onChange(((x / width * 10).roundToInt() * 10).coerceIn(10, 100))
        Box(
            Modifier.fillMaxWidth(value / 100f).fillMaxHeight().background(gradient(LightsColors), CircleShape),
        )
        Row(
            Modifier.fillMaxWidth().fillMaxHeight()
                .pointerInput(Unit) { detectTapGestures { pick(it.x) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> pick(change.position.x) } }
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlyphIcon(Glyph.Bulb, Ink, 20.dp)
            Text("$value%", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
